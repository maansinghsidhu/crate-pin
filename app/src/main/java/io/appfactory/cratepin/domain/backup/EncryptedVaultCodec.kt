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

private val VAULT_MAGIC = byteArrayOf('C'.code.toByte(), 'P'.code.toByte(), 'V'.code.toByte(), '1'.code.toByte())
private const val SALT_BYTES = 16
private const val IV_BYTES = 12
private const val TAG_BITS = 128
private const val KEY_BITS = 256
private const val PBKDF2_ITERATIONS = 120_000
private const val ENTRY_MANIFEST = "manifest.json"
private const val ENTRY_ENCRYPTED = "vault.enc"
private const val ENTRY_PLAIN = "vault.json"

/**
 * Password-protected AES-256-GCM + PBKDF2-HMAC-SHA256 ZIP backup encoder/decoder,
 * with clean fallback to unencrypted ZIP/JSON when passphrase is left blank.
 */
object EncryptedVaultCodec {
    const val MAX_ARCHIVE_BYTES = 50L * 1024L * 1024L
    const val MAX_ENTRY_BYTES = 50L * 1024L * 1024L
    const val MAX_ZIP_ENTRIES = 32
    const val MAX_ID_LENGTH = 128
    const val MAX_STRING_LENGTH = 2_000
    const val MAX_ROOMS = 500
    const val MAX_BINS = 5_000
    const val MAX_ITEMS = 25_000
    const val MAX_PANELS = 200
    const val MAX_BREAKERS = 5_000
    const val MAX_PHOTOS = 2_000
    const val MAX_PHOTO_KEY_LENGTH = 512
    const val MAX_PHOTO_BASE64_LENGTH = 12 * 1024 * 1024
    const val MAX_TOTAL_PHOTO_BASE64_LENGTH = 48 * 1024 * 1024

    val json: Json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            prettyPrint = true
            allowSpecialFloatingPointValues = true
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
                zip.write(encryptVaultBytes(jsonBytes, cleanPass))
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

    internal fun validatePayload(payload: VaultBackupPayload): VaultBackupPayload = validateVaultBackupPayload(payload)
}

private fun decodeZipBytes(bytes: ByteArray, passphrase: String?): DecodedBackupResult {
    val entries = readZipEntries(bytes)
    val manifestBytes = entries[ENTRY_MANIFEST]
    val encryptedBytes = entries[ENTRY_ENCRYPTED]
    val plainBytes = entries[ENTRY_PLAIN]

    val manifest =
        manifestBytes?.let {
            runCatching {
                EncryptedVaultCodec.json.decodeFromString<VaultBackupManifest>(it.toString(Charsets.UTF_8))
            }.getOrNull()
        }

    val plainJsonBytes =
        when {
            encryptedBytes != null -> {
                val cleanPass = passphrase?.trim().orEmpty()
                require(cleanPass.isNotEmpty()) { "Passphrase required to unlock encrypted CratePin backup." }
                decryptVaultBytes(encryptedBytes, cleanPass)
            }
            plainBytes != null -> plainBytes
            else -> error("Backup archive is missing vault payload.")
        }

    val payload = parseAndValidatePayload(plainJsonBytes.toString(Charsets.UTF_8))
    return DecodedBackupResult(manifest = manifest, payload = payload)
}

private fun parseAndValidatePayload(rawText: String): VaultBackupPayload {
    val rootObj = EncryptedVaultCodec.json.parseToJsonElement(rawText).jsonObject
    require("tenantId" in rootObj) {
        "Backup payload is missing required 'tenantId' field."
    }
    val payload = EncryptedVaultCodec.json.decodeFromJsonElement<VaultBackupPayload>(rootObj)
    return validateVaultBackupPayload(payload)
}

private fun readZipEntries(bytes: ByteArray): Map<String, ByteArray> {
    val extracted = HashMap<String, ByteArray>()
    val knownNames = setOf(ENTRY_MANIFEST, ENTRY_ENCRYPTED, ENTRY_PLAIN)
    var totalUncompressedBytes = 0L
    var entryCount = 0
    ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
        var entry = zip.nextEntry
        while (entry != null) {
            entryCount++
            require(entryCount <= EncryptedVaultCodec.MAX_ZIP_ENTRIES) {
                "Backup archive exceeds maximum entry count (${EncryptedVaultCodec.MAX_ZIP_ENTRIES})."
            }
            val entryBytes =
                if (entry.isDirectory) {
                    ByteArray(0)
                } else {
                    EncryptedVaultCodec.readBounded(zip, EncryptedVaultCodec.MAX_ENTRY_BYTES)
                }
            totalUncompressedBytes += entryBytes.size.toLong()
            require(totalUncompressedBytes <= EncryptedVaultCodec.MAX_ARCHIVE_BYTES) {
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

private fun encryptVaultBytes(plain: ByteArray, passphrase: String): ByteArray {
    val rng = SecureRandom()
    val salt = ByteArray(SALT_BYTES).also { rng.nextBytes(it) }
    val iv = ByteArray(IV_BYTES).also { rng.nextBytes(it) }
    val key = deriveVaultAesKey(passphrase, salt)
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
    val encrypted = cipher.doFinal(plain)

    return ByteBuffer
        .allocate(VAULT_MAGIC.size + 1 + salt.size + 1 + iv.size + encrypted.size)
        .put(VAULT_MAGIC)
        .put(salt.size.toByte())
        .put(salt)
        .put(iv.size.toByte())
        .put(iv)
        .put(encrypted)
        .array()
}

private fun decryptVaultBytes(blob: ByteArray, passphrase: String): ByteArray {
    require(blob.size > VAULT_MAGIC.size + 2) { "Corrupted encrypted backup header." }
    for (i in VAULT_MAGIC.indices) {
        require(blob[i] == VAULT_MAGIC[i]) { "Unsupported CratePin encrypted format." }
    }
    val buf = ByteBuffer.wrap(blob, VAULT_MAGIC.size, blob.size - VAULT_MAGIC.size)
    val saltLen = buf.get().toInt() and 0xFF
    require(saltLen in 8..64 && buf.remaining() > saltLen + 2) { "Invalid backup salt length." }
    val salt = ByteArray(saltLen).also { buf.get(it) }
    val ivLen = buf.get().toInt() and 0xFF
    require(ivLen in 8..32 && buf.remaining() > ivLen) { "Invalid backup IV length." }
    val iv = ByteArray(ivLen).also { buf.get(it) }
    val cipherBytes = ByteArray(buf.remaining()).also { buf.get(it) }

    val key = deriveVaultAesKey(passphrase, salt)
    return try {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        cipher.doFinal(cipherBytes)
    } catch (ex: GeneralSecurityException) {
        throw IllegalArgumentException("Incorrect passphrase or corrupted encrypted backup.", ex)
    }
}

private fun deriveVaultAesKey(passphrase: String, salt: ByteArray): SecretKeySpec {
    val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
    val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_BITS)
    val keyBytes = factory.generateSecret(spec).encoded
    spec.clearPassword()
    return SecretKeySpec(keyBytes, "AES")
}
