package io.appfactory.cratepin.data.repository

import androidx.room.withTransaction
import io.appfactory.cratepin.data.local.CratePinDatabase
import io.appfactory.cratepin.data.local.toDomain
import io.appfactory.cratepin.data.local.toEntity
import io.appfactory.cratepin.domain.backup.VaultBackupPayload
import java.io.File
import java.util.Base64

internal object CratePinBackupHelper {
    private const val MAX_PHOTO_BYTES = 8L * 1024L * 1024L
    private const val MAX_TOTAL_PHOTO_BYTES = 36L * 1024L * 1024L
    private const val MAX_PHOTO_BASE64_CHARS = 12 * 1024 * 1024

    suspend fun exportPayload(database: CratePinDatabase): VaultBackupPayload {
        val rooms = database.roomDao().snapshot().map { it.toDomain() }
        val bins = database.binDao().snapshot().map { it.toDomain() }
        val items = database.itemDao().snapshot().map { it.toDomain() }
        val panels = database.breakerPanelDao().snapshot().map { it.toDomain() }
        val breakers = database.breakerDao().snapshot().map { it.toDomain() }

        val photoPaths = buildSet {
            bins.forEach { it.photoPath?.takeIf(String::isNotBlank)?.let(::add) }
            items.forEach { it.photoPath?.takeIf(String::isNotBlank)?.let(::add) }
            panels.forEach { it.photoPath?.takeIf(String::isNotBlank)?.let(::add) }
        }
        val embeddedPhotos = LinkedHashMap<String, String>(photoPaths.size)
        val encoder = Base64.getEncoder()
        var totalExportedBytes = 0L
        photoPaths.forEach { path ->
            runCatching {
                val file = File(path)
                val size = file.length()
                if (file.isFile && file.canRead() && size in 1L..MAX_PHOTO_BYTES) {
                    if (totalExportedBytes + size <= MAX_TOTAL_PHOTO_BYTES) {
                        val bytes = file.readBytes()
                        totalExportedBytes += bytes.size.toLong()
                        embeddedPhotos[path] = encoder.encodeToString(bytes)
                    }
                }
            }
        }

        return VaultBackupPayload(
            exportedAtMs = System.currentTimeMillis(),
            rooms = rooms,
            bins = bins,
            items = items,
            panels = panels,
            breakers = breakers,
            embeddedPhotosBase64 = embeddedPhotos,
        )
    }

    suspend fun restorePayload(
        database: CratePinDatabase,
        photoStorageDir: File?,
        payload: VaultBackupPayload,
        replaceExisting: Boolean,
    ) {
        val oldPhotoPaths = if (replaceExisting) collectStoredPhotoPaths(database) else emptySet()
        val remappedPhotos = restoreEmbeddedPhotos(photoStorageDir, payload.embeddedPhotosBase64)
        val entities = mapEntitiesWithPhotos(payload, remappedPhotos)
        applyRestoredEntities(database, entities, replaceExisting)
        if (replaceExisting && photoStorageDir != null) {
            val activePaths = collectActivePhotoPaths(entities)
            deleteStalePhotos(photoStorageDir, oldPhotoPaths, activePaths)
        }
    }

    private data class MappedBackupEntities(
        val rooms: List<io.appfactory.cratepin.data.local.RoomZoneEntity>,
        val bins: List<io.appfactory.cratepin.data.local.StorageBinEntity>,
        val items: List<io.appfactory.cratepin.data.local.InventoryItemEntity>,
        val panels: List<io.appfactory.cratepin.data.local.BreakerPanelEntity>,
        val breakers: List<io.appfactory.cratepin.data.local.CircuitBreakerEntity>,
    )

    private fun mapEntitiesWithPhotos(
        payload: VaultBackupPayload,
        remappedPhotos: Map<String, String>,
    ): MappedBackupEntities = MappedBackupEntities(
        rooms = payload.rooms.map { it.toEntity() },
        bins = payload.bins.map { bin ->
            bin.copy(photoPath = bin.photoPath?.let { remappedPhotos[it] }).toEntity()
        },
        items = payload.items.map { item ->
            item.copy(photoPath = item.photoPath?.let { remappedPhotos[it] }).toEntity()
        },
        panels = payload.panels.map { panel ->
            panel.copy(photoPath = panel.photoPath?.let { remappedPhotos[it] }).toEntity()
        },
        breakers = payload.breakers.map { it.toEntity() },
    )

    private suspend fun applyRestoredEntities(
        database: CratePinDatabase,
        entities: MappedBackupEntities,
        replaceExisting: Boolean,
    ) {
        database.withTransaction {
            if (replaceExisting) {
                database.breakerDao().deleteAll()
                database.breakerPanelDao().deleteAll()
                database.itemDao().deleteAll()
                database.binDao().deleteAll()
                database.roomDao().deleteAll()
            }
            if (entities.rooms.isNotEmpty()) database.roomDao().upsertAll(entities.rooms)
            if (entities.bins.isNotEmpty()) database.binDao().upsertAll(entities.bins)
            if (entities.items.isNotEmpty()) database.itemDao().upsertAll(entities.items)
            if (entities.panels.isNotEmpty()) database.breakerPanelDao().upsertAll(entities.panels)
            if (entities.breakers.isNotEmpty()) database.breakerDao().upsertAll(entities.breakers)
            database.rebuildFts5Index(
                rooms = database.roomDao().snapshot(),
                bins = database.binDao().snapshot(),
                items = database.itemDao().snapshot(),
                breakers = database.breakerDao().snapshot(),
            )
        }
    }

    private fun collectActivePhotoPaths(entities: MappedBackupEntities): Set<String> = buildSet {
        entities.bins.forEach { it.photoPath?.takeIf(String::isNotBlank)?.let(::add) }
        entities.items.forEach { it.photoPath?.takeIf(String::isNotBlank)?.let(::add) }
        entities.panels.forEach { it.photoPath?.takeIf(String::isNotBlank)?.let(::add) }
    }

    private suspend fun collectStoredPhotoPaths(database: CratePinDatabase): Set<String> = buildSet {
        database.binDao().snapshot().forEach { it.photoPath?.takeIf(String::isNotBlank)?.let(::add) }
        database.itemDao().snapshot().forEach { it.photoPath?.takeIf(String::isNotBlank)?.let(::add) }
        database.breakerPanelDao().snapshot().forEach { it.photoPath?.takeIf(String::isNotBlank)?.let(::add) }
    }

    private fun deleteStalePhotos(photoStorageDir: File, oldPhotoPaths: Set<String>, activePhotoPaths: Set<String>) {
        val canonicalDir = runCatching { photoStorageDir.canonicalFile }.getOrNull() ?: return
        val activeCanonicalPaths = activePhotoPaths.mapNotNull { path ->
            runCatching { File(path).canonicalPath }.getOrNull()
        }.toSet()
        oldPhotoPaths.forEach { oldPath ->
            runCatching {
                val candidate = File(oldPath).canonicalFile
                val isInsideDir = candidate.parentFile == canonicalDir
                if (isInsideDir && candidate.path !in activeCanonicalPaths && candidate.isFile) {
                    candidate.delete()
                }
            }
        }
    }

    private fun restoreEmbeddedPhotos(
        photoStorageDir: File?,
        embeddedPhotosBase64: Map<String, String>,
    ): Map<String, String> {
        if (photoStorageDir == null || embeddedPhotosBase64.isEmpty()) return emptyMap()
        photoStorageDir.mkdirs()
        val canonicalDir = photoStorageDir.canonicalFile
        val decoder = Base64.getDecoder()
        val remapped = LinkedHashMap<String, String>(embeddedPhotosBase64.size)
        val usedFileNames = HashSet<String>()
        var totalRestoredBytes = 0L
        embeddedPhotosBase64.entries.forEachIndexed { index, (originalPath, encoded) ->
            if (encoded.length > MAX_PHOTO_BASE64_CHARS) return@forEachIndexed
            runCatching {
                val bytes = decoder.decode(encoded)
                val size = bytes.size.toLong()
                if (size <= 0L || size > MAX_PHOTO_BYTES || totalRestoredBytes + size > MAX_TOTAL_PHOTO_BYTES) {
                    return@runCatching
                }
                val baseName = sanitizeFileName(File(originalPath).name, fallback = "photo_$index.jpg")
                val uniqueName = ensureUniqueName(canonicalDir, baseName, usedFileNames)
                val targetFile = File(canonicalDir, uniqueName).canonicalFile
                if (targetFile.parentFile != canonicalDir) return@runCatching
                targetFile.writeBytes(bytes)
                totalRestoredBytes += size
                remapped[originalPath] = targetFile.absolutePath
            }
        }
        return remapped
    }

    private fun sanitizeFileName(rawName: String, fallback: String): String {
        val cleaned = rawName.replace(Regex("[^A-Za-z0-9._-]"), "_").trimStart('.')
        return cleaned.ifBlank { fallback }
    }

    private fun ensureUniqueName(photoStorageDir: File, baseName: String, usedNames: MutableSet<String>): String {
        if (baseName !in usedNames && !File(photoStorageDir, baseName).exists()) {
            usedNames.add(baseName)
            return baseName
        }
        val dotIndex = baseName.lastIndexOf('.')
        val stem = if (dotIndex > 0) baseName.substring(0, dotIndex) else baseName
        val ext = if (dotIndex > 0) baseName.substring(dotIndex) else ""
        var counter = 1
        while (true) {
            val candidate = "${stem}_$counter$ext"
            if (candidate !in usedNames && !File(photoStorageDir, candidate).exists()) {
                usedNames.add(candidate)
                return candidate
            }
            counter++
        }
    }
}
