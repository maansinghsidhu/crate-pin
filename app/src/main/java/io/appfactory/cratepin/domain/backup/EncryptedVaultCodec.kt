package io.appfactory.cratepin.domain.backup

import io.appfactory.cratepin.domain.model.BreakerPanel
import io.appfactory.cratepin.domain.model.CircuitBreaker
import io.appfactory.cratepin.domain.model.InventoryItem
import io.appfactory.cratepin.domain.model.RoomZone
import io.appfactory.cratepin.domain.model.StorageBin
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

@Serializable
data class VaultBackupManifest(
    val app: String = "CratePin",
    val tenantId: String = "crate-pin",
    val formatVersion: Int = 1,
    val encrypted: Boolean,
    val cipher: String = "AES-256-GCM",
    val kdf: String = "PBKDF2WithHmacSHA256",
    val exportedAtMs: Long,
    val roomCount: Int,
    val binCount: Int,
    val itemCount: Int,
    val panelCount: Int,
    val breakerCount: Int,
)

@Serializable
data class VaultBackupPayload(
    val schemaVersion: Int = 1,
    val tenantId: String = "crate-pin",
    val exportedAtMs: Long,
    val rooms: List<RoomZone> = emptyList(),
    val bins: List<StorageBin> = emptyList(),
    val items: List<InventoryItem> = emptyList(),
    val panels: List<BreakerPanel> = emptyList(),
    val breakers: List<CircuitBreaker> = emptyList(),
    val embeddedPhotosBase64: Map<String, String> = emptyMap(),
)

data class DecodedBackupResult(val manifest: VaultBackupManifest?, val payload: VaultBackupPayload)

/**
 * Password-protected AES-256-GCM + PBKDF2-HMAC-SHA256 ZIP backup encoder/decoder,
 * with clean fallback to unencrypted ZIP/JSON when passphrase is left blank.
 */
object EncryptedVaultCodec {
    const val MAX_ARCHIVE_BYTES = 50L * 1024L * 1024L
    const val MAX_ENTRY_BYTES = 50L * 1024L * 1024L
    private val MAGIC = byteArrayOf('C'.code.toByte(), 'P'.code.toByte(), 'V'.code.toByte(), '1'.code.toByte())
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128
    private const val KEY_BITS = 256
    private const val PBKDF2_ITERATIONS = 120_000
    private const val ENTRY_MANIFEST = "manifest.json"
    private const val ENTRY_ENCRYPTED = "vault.enc"
    private const val ENTRY_PLAIN = "vault.json"

    val json: Json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            prettyPrint = true
        }

    fun readBounded(input: InputStream, maxBytes: Long): ByteArray {
        require(maxBytes >= 0L) { "Maximum byte limit must be non-negative." }
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        val out = ByteArrayOutputStream()
        var total = 0L
        var read = input.read(buffer)
        while (read >= 0) {
            if (read > 0) {
                total += read.toLong()
                require(total <= maxBytes) { "Backup archive exceeds maximum allowed size." }
                out.write(buffer, 0, read)
            }
            read = input.read(buffer)
        }
        return out.toByteArray()
    }

    fun encodeZip(payload: VaultBackupPayload, passphrase: String?): ByteArray {
        val cleanPass = passphrase?.trim().orEmpty()
        val encrypted = cleanPass.isNotEmpty()
        val manifest =
            VaultBackupManifest(
                encrypted = encrypted,
                cipher = if (encrypted) "AES-256-GCM" else "NONE",
                kdf = if (encrypted) "PBKDF2WithHmacSHA256" else "NONE",
                exportedAtMs = payload.exportedAtMs,
                roomCount = payload.rooms.size,
                binCount = payload.bins.size,
                itemCount = payload.items.size,
                panelCount = payload.panels.size,
                breakerCount = payload.breakers.size,
            )

        val jsonBytes = json.encodeToString(payload).toByteArray(Charsets.UTF_8)
        val manifestBytes = json.encodeToString(manifest).toByteArray(Charsets.UTF_8)

        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry(ENTRY_MANIFEST))
            zip.write(manifestBytes)
            zip.closeEntry()

            if (encrypted) {
                zip.putNextEntry(ZipEntry(ENTRY_ENCRYPTED))
                zip.write(encryptBytes(jsonBytes, cleanPass))
                zip.closeEntry()
            } else {
                zip.putNextEntry(ZipEntry(ENTRY_PLAIN))
                zip.write(jsonBytes)
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }

    fun decode(bytes: ByteArray, passphrase: String?): Result<DecodedBackupResult> = runCatching {
        require(bytes.isNotEmpty()) { "Backup file is empty." }
        require(bytes.size <= MAX_ARCHIVE_BYTES) { "Backup archive exceeds maximum allowed size." }
        val isZip = bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()
        if (isZip) {
            decodeZipBytes(bytes, passphrase)
        } else {
            val rawText = bytes.toString(Charsets.UTF_8).trim()
            val payload = parseAndValidatePayload(rawText)
            DecodedBackupResult(manifest = null, payload = payload)
        }
    }

    private fun decodeZipBytes(bytes: ByteArray, passphrase: String?): DecodedBackupResult {
        val entries = readZipEntries(bytes)
        val manifestBytes = entries[ENTRY_MANIFEST]
        val encryptedBytes = entries[ENTRY_ENCRYPTED]
        val plainBytes = entries[ENTRY_PLAIN]

        val manifest =
            manifestBytes?.let {
                runCatching { json.decodeFromString<VaultBackupManifest>(it.toString(Charsets.UTF_8)) }.getOrNull()
            }

        val plainJsonBytes =
            when {
                encryptedBytes != null -> {
                    val cleanPass = passphrase?.trim().orEmpty()
                    require(cleanPass.isNotEmpty()) { "Passphrase required to unlock encrypted CratePin backup." }
                    decryptBytes(encryptedBytes!!, cleanPass)
                }
                plainBytes != null -> plainBytes!!
                else -> error("Backup archive is missing vault payload.")
            }

        val payload = parseAndValidatePayload(plainJsonBytes.toString(Charsets.UTF_8))
        return DecodedBackupResult(manifest = manifest, payload = payload)
    }

    private fun parseAndValidatePayload(rawText: String): VaultBackupPayload {
        val rootObj = json.parseToJsonElement(rawText).jsonObject
        require("tenantId" in rootObj) {
            "Backup payload is missing required 'tenantId' field."
        }
        val payload = json.decodeFromJsonElement<VaultBackupPayload>(rootObj)
        validatePayload(payload)
        return payload
    }

    private fun validatePayload(payload: VaultBackupPayload) {
        require(payload.tenantId == "crate-pin") {
            "Archive tenant '${payload.tenantId}' does not match CratePin."
        }
        require(payload.schemaVersion >= 1) {
            "Unsupported backup schemaVersion: ${payload.schemaVersion}."
        }
    }

    private fun readZipEntries(bytes: ByteArray): Map<String, ByteArray> {
        val extracted = HashMap<String, ByteArray>()
        val knownNames = setOf(ENTRY_MANIFEST, ENTRY_ENCRYPTED, ENTRY_PLAIN)
        var totalUncompressedBytes = 0L
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val entryBytes = if (entry.isDirectory) ByteArray(0) else readBounded(zip, MAX_ENTRY_BYTES)
                totalUncompressedBytes += entryBytes.size.toLong()
                require(totalUncompressedBytes <= MAX_ARCHIVE_BYTES) {
                    "Backup archive exceeds maximum allowed size."
                }
                if (!entry.isDirectory && entry.name in knownNames) {
                    extracted[entry.name] = entryBytes
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        return extracted
    }

    private fun encryptBytes(plain: ByteArray, passphrase: String): ByteArray {
        val rng = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { rng.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { rng.nextBytes(it) }
        val key = deriveAesKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        val encrypted = cipher.doFinal(plain)

        return ByteBuffer
            .allocate(MAGIC.size + 1 + salt.size + 1 + iv.size + encrypted.size)
            .put(MAGIC)
            .put(salt.size.toByte())
            .put(salt)
            .put(iv.size.toByte())
            .put(iv)
            .put(encrypted)
            .array()
    }

    private fun decryptBytes(blob: ByteArray, passphrase: String): ByteArray {
        require(blob.size > MAGIC.size + 2) { "Corrupted encrypted backup header." }
        for (i in MAGIC.indices) {
            require(blob[i] == MAGIC[i]) { "Unsupported CratePin encrypted format." }
        }
        val buf = ByteBuffer.wrap(blob, MAGIC.size, blob.size - MAGIC.size)
        val saltLen = buf.get().toInt() and 0xFF
        require(saltLen in 8..64 && buf.remaining() > saltLen + 2) { "Invalid backup salt length." }
        val salt = ByteArray(saltLen).also { buf.get(it) }
        val ivLen = buf.get().toInt() and 0xFF
        require(ivLen in 8..32 && buf.remaining() > ivLen) { "Invalid backup IV length." }
        val iv = ByteArray(ivLen).also { buf.get(it) }
        val cipherBytes = ByteArray(buf.remaining()).also { buf.get(it) }

        val key = deriveAesKey(passphrase, salt)
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
            cipher.doFinal(cipherBytes)
        } catch (ex: GeneralSecurityException) {
            throw IllegalArgumentException("Incorrect passphrase or corrupted encrypted backup.", ex)
        }
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_BITS)
        val keyBytes = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(keyBytes, "AES")
    }
}
