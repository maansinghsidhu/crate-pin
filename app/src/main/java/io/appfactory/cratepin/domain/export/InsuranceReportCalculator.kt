package io.appfactory.cratepin.domain.export

import io.appfactory.cratepin.domain.model.InventoryItem
import io.appfactory.cratepin.domain.model.RoomZone
import io.appfactory.cratepin.domain.model.StorageBin
import io.appfactory.cratepin.domain.model.ValueFormatter

data class RoomValuationRow(
    val roomId: String,
    val roomName: String,
    val binCount: Int,
    val itemCount: Int,
    val totalValueCents: Long,
)

data class CategoryValuationRow(
    val category: String,
    val itemCount: Int,
    val totalValueCents: Long,
    val shareFraction: Float,
)

data class InsuranceValuationSummary(
    val totalRooms: Int,
    val totalBins: Int,
    val totalItems: Int,
    val totalUnits: Int,
    val totalReplacementValueCents: Long,
    val roomBreakdown: List<RoomValuationRow>,
    val categoryBreakdown: List<CategoryValuationRow>,
)

object InsuranceReportCalculator {
    fun summarize(
        rooms: List<RoomZone>,
        bins: List<StorageBin>,
        items: List<InventoryItem>,
    ): InsuranceValuationSummary {
        val binsByRoom = bins.groupBy { it.roomId }
        val itemsByBin = items.groupBy { it.binId }

        val roomRows =
            rooms.map { room ->
                val roomBins = binsByRoom[room.id].orEmpty()
                val roomItems = roomBins.flatMap { bin -> itemsByBin[bin.id].orEmpty() }
                RoomValuationRow(
                    roomId = room.id,
                    roomName = room.name,
                    binCount = roomBins.size,
                    itemCount = roomItems.size,
                    totalValueCents = roomItems.fold(0L) { acc, item ->
                        ValueFormatter.safeAdd(acc, item.totalValueCents)
                    },
                )
            }.sortedByDescending { it.totalValueCents }

        val totalValue = items.fold(0L) { acc, item -> ValueFormatter.safeAdd(acc, item.totalValueCents) }
        val categoryRows =
            items
                .groupBy { it.category.ifBlank { "General" } }
                .map { (cat, catItems) ->
                    val catTotal = catItems.fold(0L) { acc, item -> ValueFormatter.safeAdd(acc, item.totalValueCents) }
                    val fraction =
                        if (totalValue > 0L) {
                            (catTotal.toDouble() / totalValue.toDouble()).toFloat().coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                    CategoryValuationRow(
                        category = cat,
                        itemCount = catItems.size,
                        totalValueCents = catTotal,
                        shareFraction = fraction,
                    )
                }.sortedByDescending { it.totalValueCents }

        return InsuranceValuationSummary(
            totalRooms = rooms.size,
            totalBins = bins.size,
            totalItems = items.size,
            totalUnits = items.sumOf { it.quantity.coerceAtLeast(0) },
            totalReplacementValueCents = totalValue,
            roomBreakdown = roomRows,
            categoryBreakdown = categoryRows,
        )
    }
}
