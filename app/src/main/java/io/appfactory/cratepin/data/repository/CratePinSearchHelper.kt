package io.appfactory.cratepin.data.repository

import io.appfactory.cratepin.data.local.CircuitBreakerEntity
import io.appfactory.cratepin.data.local.CratePinDatabase
import io.appfactory.cratepin.data.local.InventoryItemEntity
import io.appfactory.cratepin.data.local.RoomZoneEntity
import io.appfactory.cratepin.data.local.StorageBinEntity
import io.appfactory.cratepin.data.local.toDomain
import io.appfactory.cratepin.domain.model.UnifiedSearchResult

internal object CratePinSearchHelper {
    private data class SearchIndexMaps(
        val roomsById: Map<String, RoomZoneEntity>,
        val binsById: Map<String, StorageBinEntity>,
        val itemsById: Map<String, InventoryItemEntity>,
        val breakersById: Map<String, CircuitBreakerEntity>,
        val itemCountByBin: Map<String, Int>,
    )

    suspend fun searchUnified(database: CratePinDatabase, rawQuery: String): List<UnifiedSearchResult> {
        val trimmed = rawQuery.trim()
        val matchExpr = if (trimmed.isEmpty()) "" else CratePinDatabase.buildFtsMatchQuery(trimmed)
        if (matchExpr.isEmpty()) return emptyList()

        val ftsHits = database.queryFts5(matchExpr)
        val roomsById = database.roomDao().snapshot().associateBy { it.id }
        val bins = database.binDao().snapshot()
        val binsById = bins.associateBy { it.id }
        val items = database.itemDao().snapshot()
        val itemCountByBin = items.groupingBy { it.binId }.eachCount()

        return if (ftsHits != null) {
            val maps = SearchIndexMaps(
                roomsById = roomsById,
                binsById = binsById,
                itemsById = items.associateBy { it.id },
                breakersById = database.breakerDao().snapshot().associateBy { it.id },
                itemCountByBin = itemCountByBin,
            )
            hydrateFtsHits(ftsHits, maps)
        } else {
            fallbackLikeSearch(
                database = database,
                rawQuery = trimmed,
                roomsById = roomsById,
                binsById = binsById,
                itemCountByBin = itemCountByBin,
            )
        }
    }

    private fun hydrateFtsHits(ftsHits: List<Pair<String, String>>, maps: SearchIndexMaps): List<UnifiedSearchResult> {
        val seen = HashSet<String>(ftsHits.size)
        val results = ArrayList<UnifiedSearchResult>(ftsHits.size)
        for ((docType, docId) in ftsHits) {
            val result = resolveMatch(docType, docId, maps)
            if (result != null && seen.add(result.stableId)) {
                results += result
            }
        }
        return results
    }

    private fun resolveMatch(docType: String, docId: String, maps: SearchIndexMaps): UnifiedSearchResult? =
        when (docType) {
            CratePinDatabase.DOC_TYPE_BIN -> resolveBinMatch(docId, maps)
            CratePinDatabase.DOC_TYPE_ITEM -> resolveItemMatch(docId, maps)
            CratePinDatabase.DOC_TYPE_BREAKER -> resolveBreakerMatch(docId, maps)
            else -> null
        }

    private fun resolveBinMatch(docId: String, maps: SearchIndexMaps): UnifiedSearchResult.BinMatch? {
        val bin = maps.binsById[docId] ?: return null
        return UnifiedSearchResult.BinMatch(
            bin = bin.toDomain(),
            roomName = maps.roomsById[bin.roomId]?.name.orEmpty(),
            itemCount = maps.itemCountByBin[bin.id] ?: 0,
        )
    }

    private fun resolveItemMatch(docId: String, maps: SearchIndexMaps): UnifiedSearchResult.ItemMatch? {
        val item = maps.itemsById[docId] ?: return null
        val bin = maps.binsById[item.binId]
        val roomName = bin?.let { maps.roomsById[it.roomId]?.name }.orEmpty()
        return UnifiedSearchResult.ItemMatch(
            item = item.toDomain(),
            bin = bin?.toDomain(),
            roomName = roomName,
        )
    }

    private fun resolveBreakerMatch(docId: String, maps: SearchIndexMaps): UnifiedSearchResult.BreakerMatch? {
        val breaker = maps.breakersById[docId] ?: return null
        val roomName = breaker.roomId?.let { maps.roomsById[it]?.name }.orEmpty()
        return UnifiedSearchResult.BreakerMatch(
            breaker = breaker.toDomain(),
            roomName = roomName,
        )
    }

    private suspend fun fallbackLikeSearch(
        database: CratePinDatabase,
        rawQuery: String,
        roomsById: Map<String, RoomZoneEntity>,
        binsById: Map<String, StorageBinEntity>,
        itemCountByBin: Map<String, Int>,
    ): List<UnifiedSearchResult> {
        val escaped = rawQuery
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_")
        val pattern = "%$escaped%"
        val binMatches = database.binDao().searchBinsFallback(pattern).map { bin ->
            UnifiedSearchResult.BinMatch(
                bin = bin.toDomain(),
                roomName = roomsById[bin.roomId]?.name.orEmpty(),
                itemCount = itemCountByBin[bin.id] ?: 0,
            )
        }
        val itemMatches = database.itemDao().searchItemsFallback(pattern).map { item ->
            val bin = binsById[item.binId]
            val roomName = bin?.let { roomsById[it.roomId]?.name }.orEmpty()
            UnifiedSearchResult.ItemMatch(
                item = item.toDomain(),
                bin = bin?.toDomain(),
                roomName = roomName,
            )
        }
        val breakerMatches = database.breakerDao().searchBreakersFallback(pattern).map { breaker ->
            val roomName = breaker.roomId?.let { roomsById[it]?.name }.orEmpty()
            UnifiedSearchResult.BreakerMatch(
                breaker = breaker.toDomain(),
                roomName = roomName,
            )
        }
        return binMatches + itemMatches + breakerMatches
    }
}
