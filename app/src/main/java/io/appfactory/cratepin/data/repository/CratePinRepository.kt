package io.appfactory.cratepin.data.repository

import androidx.room.withTransaction
import io.appfactory.cratepin.data.local.CircuitBreakerEntity
import io.appfactory.cratepin.data.local.CratePinDatabase
import io.appfactory.cratepin.data.local.InventoryItemEntity
import io.appfactory.cratepin.data.local.StorageBinEntity
import io.appfactory.cratepin.data.local.toDomain
import io.appfactory.cratepin.data.local.toEntity
import io.appfactory.cratepin.domain.backup.VaultBackupPayload
import io.appfactory.cratepin.domain.model.BreakerPanel
import io.appfactory.cratepin.domain.model.BreakerStatus
import io.appfactory.cratepin.domain.model.CircuitBreaker
import io.appfactory.cratepin.domain.model.InventoryItem
import io.appfactory.cratepin.domain.model.RoomZone
import io.appfactory.cratepin.domain.model.StorageBin
import io.appfactory.cratepin.domain.model.UnifiedSearchResult
import io.appfactory.cratepin.domain.model.ValueFormatter
import io.appfactory.cratepin.domain.model.VaultSummaryStats
import io.appfactory.cratepin.domain.qr.ParsedQrCode
import io.appfactory.cratepin.domain.qr.QrPayloadCodec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.io.File

data class WidgetSnapshot(
    val bins: List<StorageBin>,
    val panels: List<BreakerPanel>,
    val breakers: List<CircuitBreaker>,
    val stats: VaultSummaryStats,
)

// Single repository facade coordinating 5 Room tables, unified FTS5 indexing, QR lookup, and backups.
@Suppress("TooManyFunctions")
class CratePinRepository(private val database: CratePinDatabase, private val photoStorageDir: File? = null) {
    private val roomDao = database.roomDao()
    private val binDao = database.binDao()
    private val itemDao = database.itemDao()
    private val panelDao = database.breakerPanelDao()
    private val breakerDao = database.breakerDao()

    val roomsFlow: Flow<List<RoomZone>> =
        roomDao.observeAll().map { list -> list.map { it.toDomain() } }

    val binsFlow: Flow<List<StorageBin>> =
        binDao.observeAll().map { list -> list.map { it.toDomain() } }

    val itemsFlow: Flow<List<InventoryItem>> =
        itemDao.observeAll().map { list -> list.map { it.toDomain() } }

    val panelsFlow: Flow<List<BreakerPanel>> =
        panelDao.observeAll().map { list -> list.map { it.toDomain() } }

    val breakersFlow: Flow<List<CircuitBreaker>> =
        breakerDao.observeAll().map { list -> list.map { it.toDomain() } }

    val summaryStatsFlow: Flow<VaultSummaryStats> =
        combine(
            roomsFlow,
            binsFlow,
            itemsFlow,
            panelsFlow,
            breakersFlow,
        ) { rooms, bins, items, panels, breakers ->
            computeSummaryStats(rooms, bins, items, panels, breakers)
        }

    suspend fun upsertRoom(room: RoomZone) {
        val entity = room.toEntity()
        database.withTransaction {
            roomDao.upsert(entity)
            val bins = binDao.snapshot().filter { it.roomId == room.id }
            val itemsByBin = itemDao.snapshot().groupBy { it.binId }
            bins.forEach { bin ->
                syncBinFts5(bin, room.name)
                itemsByBin[bin.id].orEmpty().forEach { item ->
                    syncItemFts5(item, bin, room.name)
                }
            }
            breakerDao.snapshot().filter { it.roomId == room.id }.forEach { breaker ->
                syncBreakerFts5(breaker, room.name)
            }
        }
    }

    suspend fun deleteRoom(roomId: String) {
        val candidatePhotos = LinkedHashSet<String>()
        database.withTransaction {
            val binIds = binDao.findIdsByRoomId(roomId)
            val binIdSet = binIds.toHashSet()
            binDao.snapshot().forEach { bin ->
                if (bin.id in binIdSet) {
                    bin.photoPath?.takeIf(String::isNotBlank)?.let(candidatePhotos::add)
                }
            }
            itemDao.snapshot().forEach { item ->
                if (item.binId in binIdSet) {
                    item.photoPath?.takeIf(String::isNotBlank)?.let(candidatePhotos::add)
                }
            }
            binIds.forEach { binId ->
                itemDao.findIdsByBinId(binId).forEach { itemId ->
                    database.deleteFts5Doc(CratePinDatabase.DOC_TYPE_ITEM, itemId)
                }
                database.deleteFts5Doc(CratePinDatabase.DOC_TYPE_BIN, binId)
            }
            binIds.chunked(500).forEach { chunk ->
                itemDao.deleteByBinIds(chunk)
            }
            val now = System.currentTimeMillis()
            breakerDao.snapshot()
                .filter { it.roomId == roomId }
                .forEach { breaker ->
                    val updated = breaker.copy(roomId = null, updatedAtMs = now)
                    breakerDao.upsert(updated)
                    syncBreakerFts5(updated, null)
                }
            binDao.deleteByRoomId(roomId)
            roomDao.deleteById(roomId)
        }
        deleteOwnedPhotosIfUnreferenced(candidatePhotos)
    }

    suspend fun findBinById(binId: String): StorageBin? = binDao.findById(binId)?.toDomain()

    suspend fun upsertBin(bin: StorageBin) {
        val entity = bin.toEntity()
        database.withTransaction {
            binDao.upsert(entity)
            val roomName = roomDao.findById(entity.roomId)?.name
            syncBinFts5(entity, roomName)
            itemDao.snapshot().filter { it.binId == entity.id }.forEach { item ->
                syncItemFts5(item, entity, roomName)
            }
        }
    }

    suspend fun deleteBin(binId: String) {
        val candidatePhotos = LinkedHashSet<String>()
        database.withTransaction {
            binDao.findById(binId)?.photoPath?.takeIf(String::isNotBlank)?.let(candidatePhotos::add)
            itemDao.snapshot().forEach { item ->
                if (item.binId == binId) {
                    item.photoPath?.takeIf(String::isNotBlank)?.let(candidatePhotos::add)
                }
            }
            itemDao.findIdsByBinId(binId).forEach { itemId ->
                database.deleteFts5Doc(CratePinDatabase.DOC_TYPE_ITEM, itemId)
            }
            itemDao.deleteByBinId(binId)
            binDao.deleteById(binId)
            database.deleteFts5Doc(CratePinDatabase.DOC_TYPE_BIN, binId)
        }
        deleteOwnedPhotosIfUnreferenced(candidatePhotos)
    }

    suspend fun findBinByQr(rawPayload: String): StorageBin? {
        val parsed = QrPayloadCodec.parse(rawPayload) ?: return null
        return when (parsed) {
            is ParsedQrCode.CratePinBin ->
                (binDao.findById(parsed.binId) ?: binDao.findByQrPayload(parsed.rawPayload))?.toDomain()
            is ParsedQrCode.ExternalSticker ->
                binDao.findByQrPayload(parsed.rawPayload)?.toDomain()
            is ParsedQrCode.CratePinBreaker -> null
        }
    }

    suspend fun bindExternalQrToBin(binId: String, rawQr: String) {
        val cleanQr = rawQr.trim()
        if (cleanQr.isEmpty()) return
        database.withTransaction {
            val existing = binDao.findById(binId) ?: return@withTransaction
            val updated = existing.copy(
                qrPayload = cleanQr,
                updatedAtMs = System.currentTimeMillis(),
            )
            binDao.upsert(updated)
            val roomName = roomDao.findById(updated.roomId)?.name
            syncBinFts5(updated, roomName)
        }
    }

    suspend fun upsertItem(item: InventoryItem) {
        val entity = item.toEntity()
        database.withTransaction {
            itemDao.upsert(entity)
            val bin = binDao.findById(entity.binId)
            val roomName = bin?.let { roomDao.findById(it.roomId)?.name }
            syncItemFts5(entity, bin, roomName)
        }
    }

    suspend fun updateItemPin(itemId: String, pinX: Float?, pinY: Float?) {
        val safeX = pinX?.takeIf { it.isFinite() }?.coerceIn(0f, 1f)
        val safeY = pinY?.takeIf { it.isFinite() }?.coerceIn(0f, 1f)
        database.withTransaction {
            val existing = itemDao.findById(itemId) ?: return@withTransaction
            val updated = existing.copy(
                pinX = safeX,
                pinY = safeY,
                updatedAtMs = System.currentTimeMillis(),
            )
            itemDao.upsert(updated)
        }
    }

    suspend fun deleteItem(itemId: String) {
        val candidatePhotos = LinkedHashSet<String>()
        database.withTransaction {
            itemDao.findById(itemId)?.photoPath?.takeIf(String::isNotBlank)?.let(candidatePhotos::add)
            itemDao.deleteById(itemId)
            database.deleteFts5Doc(CratePinDatabase.DOC_TYPE_ITEM, itemId)
        }
        deleteOwnedPhotosIfUnreferenced(candidatePhotos)
    }

    suspend fun findPanelById(panelId: String): BreakerPanel? = panelDao.findById(panelId)?.toDomain()

    suspend fun upsertPanel(panel: BreakerPanel) {
        panelDao.upsert(panel.toEntity())
    }

    suspend fun deletePanel(panelId: String) {
        val candidatePhotos = LinkedHashSet<String>()
        database.withTransaction {
            panelDao.findById(panelId)?.photoPath?.takeIf(String::isNotBlank)?.let(candidatePhotos::add)
            breakerDao.findIdsByPanelId(panelId).forEach { breakerId ->
                database.deleteFts5Doc(CratePinDatabase.DOC_TYPE_BREAKER, breakerId)
            }
            breakerDao.deleteByPanelId(panelId)
            panelDao.deleteById(panelId)
        }
        deleteOwnedPhotosIfUnreferenced(candidatePhotos)
    }

    suspend fun upsertBreaker(breaker: CircuitBreaker) {
        val entity = breaker.toEntity()
        database.withTransaction {
            breakerDao.upsert(entity)
            val roomName = entity.roomId?.let { roomDao.findById(it)?.name }
            syncBreakerFts5(entity, roomName)
        }
    }

    suspend fun updateBreakerPin(breakerId: String, pinX: Float?, pinY: Float?) {
        val safeX = pinX?.takeIf { it.isFinite() }?.coerceIn(0f, 1f)
        val safeY = pinY?.takeIf { it.isFinite() }?.coerceIn(0f, 1f)
        database.withTransaction {
            val existing = breakerDao.findById(breakerId) ?: return@withTransaction
            val updated = existing.copy(
                pinX = safeX,
                pinY = safeY,
                updatedAtMs = System.currentTimeMillis(),
            )
            breakerDao.upsert(updated)
        }
    }

    suspend fun cycleBreakerStatus(breakerId: String) {
        database.withTransaction {
            val existing = breakerDao.findById(breakerId) ?: return@withTransaction
            val next = BreakerStatus.fromName(existing.statusName).nextCycle()
            val updated = existing.copy(
                statusName = next.name,
                updatedAtMs = System.currentTimeMillis(),
            )
            breakerDao.upsert(updated)
            val roomName = updated.roomId?.let { roomDao.findById(it)?.name }
            syncBreakerFts5(updated, roomName)
        }
    }

    suspend fun setBreakerStatus(breakerId: String, status: BreakerStatus) {
        database.withTransaction {
            val existing = breakerDao.findById(breakerId) ?: return@withTransaction
            val updated = existing.copy(
                statusName = status.name,
                updatedAtMs = System.currentTimeMillis(),
            )
            breakerDao.upsert(updated)
            val roomName = updated.roomId?.let { roomDao.findById(it)?.name }
            syncBreakerFts5(updated, roomName)
        }
    }

    suspend fun deleteBreaker(breakerId: String) {
        database.withTransaction {
            breakerDao.deleteById(breakerId)
            database.deleteFts5Doc(CratePinDatabase.DOC_TYPE_BREAKER, breakerId)
        }
    }

    suspend fun searchUnified(query: String): List<UnifiedSearchResult> =
        CratePinSearchHelper.searchUnified(database, query)

    suspend fun exportBackupPayload(): VaultBackupPayload = CratePinBackupHelper.exportPayload(database)

    suspend fun restoreBackupPayload(payload: VaultBackupPayload, replaceExisting: Boolean) {
        CratePinBackupHelper.restorePayload(database, photoStorageDir, payload, replaceExisting)
    }

    suspend fun snapshotForWidget(): WidgetSnapshot {
        val rooms = roomDao.snapshot().map { it.toDomain() }
        val bins = binDao.snapshot().map { it.toDomain() }
        val items = itemDao.snapshot().map { it.toDomain() }
        val panels = panelDao.snapshot().map { it.toDomain() }
        val breakers = breakerDao.snapshot().map { it.toDomain() }
        return WidgetSnapshot(
            bins = bins,
            panels = panels,
            breakers = breakers,
            stats = computeSummaryStats(rooms, bins, items, panels, breakers),
        )
    }

    private fun syncBinFts5(bin: StorageBinEntity, roomName: String?) {
        val body = joinNonBlank(roomName, bin.category, bin.shelfPosition, bin.notes)
        database.upsertFts5Doc(
            docType = CratePinDatabase.DOC_TYPE_BIN,
            docId = bin.id,
            title = bin.label,
            body = body,
            codeTag = bin.codeTag,
        )
    }

    private fun syncItemFts5(item: InventoryItemEntity, bin: StorageBinEntity?, roomName: String?) {
        val body = joinNonBlank(
            item.category,
            item.brand,
            item.modelNumber,
            item.serialNumber,
            item.tagsCsv,
            item.notes,
            bin?.label,
            roomName,
        )
        database.upsertFts5Doc(
            docType = CratePinDatabase.DOC_TYPE_ITEM,
            docId = item.id,
            title = item.name,
            body = body,
            codeTag = bin?.codeTag ?: item.category,
        )
    }

    private fun syncBreakerFts5(breaker: CircuitBreakerEntity, roomName: String?) {
        val body = joinNonBlank(
            breaker.panelName,
            "Slot ${breaker.slotNumber}",
            "${breaker.amperage}A",
            breaker.breakerTypeKey,
            breaker.statusName,
            roomName,
            breaker.notes,
        )
        database.upsertFts5Doc(
            docType = CratePinDatabase.DOC_TYPE_BREAKER,
            docId = breaker.id,
            title = breaker.label,
            body = body,
            codeTag = "${breaker.amperage}A S${breaker.slotNumber}",
        )
    }

    private fun computeSummaryStats(
        rooms: List<RoomZone>,
        bins: List<StorageBin>,
        items: List<InventoryItem>,
        panels: List<BreakerPanel>,
        breakers: List<CircuitBreaker>,
    ): VaultSummaryStats {
        val lastActivity = maxOf(
            rooms.maxOfOrNull { it.updatedAtMs } ?: 0L,
            bins.maxOfOrNull { it.updatedAtMs } ?: 0L,
            items.maxOfOrNull { it.updatedAtMs } ?: 0L,
            panels.maxOfOrNull { it.updatedAtMs } ?: 0L,
            breakers.maxOfOrNull { it.updatedAtMs } ?: 0L,
        )
        return VaultSummaryStats(
            totalRooms = rooms.size,
            totalBins = bins.size,
            totalItems = items.size,
            totalItemUnits = items.sumOf { it.quantity.coerceAtLeast(0) },
            totalInsuredValueCents = items.fold(0L) { acc, item ->
                ValueFormatter.safeAdd(acc, item.totalValueCents)
            },
            totalPanels = panels.size,
            totalBreakers = breakers.size,
            trippedBreakerCount = breakers.count { it.status == BreakerStatus.TRIPPED },
            lastActivityMs = lastActivity,
        )
    }

    private suspend fun deleteOwnedPhotosIfUnreferenced(candidatePaths: Set<String>) {
        val canonicalDir = photoStorageDir?.let { runCatching { it.canonicalFile }.getOrNull() }
        if (canonicalDir != null && candidatePaths.isNotEmpty()) {
            val remainingCanonicalPaths = collectRemainingCanonicalPhotoPaths()
            candidatePaths.forEach { rawPath ->
                deletePhotoIfOwnedAndUnused(rawPath, canonicalDir, remainingCanonicalPaths)
            }
        }
    }

    private suspend fun collectRemainingCanonicalPhotoPaths(): Set<String> = buildSet {
        binDao.snapshot().forEach { addCanonicalPath(it.photoPath) }
        itemDao.snapshot().forEach { addCanonicalPath(it.photoPath) }
        panelDao.snapshot().forEach { addCanonicalPath(it.photoPath) }
    }

    private fun MutableSet<String>.addCanonicalPath(rawPath: String?) {
        val clean = rawPath?.takeIf(String::isNotBlank) ?: return
        runCatching { File(clean).canonicalPath }.getOrNull()?.let(::add)
    }

    private fun deletePhotoIfOwnedAndUnused(rawPath: String, canonicalDir: File, remainingPaths: Set<String>) {
        runCatching {
            val candidate = File(rawPath).canonicalFile
            val isOwned = candidate.toPath().startsWith(canonicalDir.toPath()) && candidate != canonicalDir
            if (isOwned && candidate.path !in remainingPaths && candidate.isFile) {
                candidate.delete()
            }
        }
    }

    private fun joinNonBlank(vararg parts: String?): String =
        parts.mapNotNull { it?.trim() }.filter { it.isNotEmpty() }.joinToString(" ")
}
