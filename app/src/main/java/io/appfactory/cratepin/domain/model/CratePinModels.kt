package io.appfactory.cratepin.domain.model

import androidx.annotation.StringRes
import io.appfactory.cratepin.R
import kotlinx.serialization.Serializable

@Serializable
enum class ZoneType(val firestoreKey: String, val label: String, val defaultColorHex: String) {
    GARAGE("garage", "Garage", "#0284C7"),
    BASEMENT("basement", "Basement", "#0EA5E9"),
    ATTIC("attic", "Attic", "#D97706"),
    CLOSET("closet", "Closet", "#7C3AED"),
    KITCHEN("kitchen", "Kitchen", "#059669"),
    BEDROOM("bedroom", "Bedroom", "#4F46E5"),
    LIVING("living", "Living", "#0D9488"),
    OFFICE("office", "Office", "#2563EB"),
    SHED("shed", "Shed", "#B45309"),
    UTILITY("utility", "Utility", "#E11D48"),
    OTHER("other", "Other", "#475569"),
    ;

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            GARAGE -> R.string.zone_garage
            BASEMENT -> R.string.zone_basement
            ATTIC -> R.string.zone_attic
            CLOSET -> R.string.zone_closet
            KITCHEN -> R.string.zone_kitchen
            BEDROOM -> R.string.zone_bedroom
            LIVING -> R.string.zone_living
            OFFICE -> R.string.zone_office
            SHED -> R.string.zone_shed
            UTILITY -> R.string.zone_utility
            OTHER -> R.string.zone_other
        }

    companion object {
        fun fromKey(key: String?): ZoneType =
            entries.firstOrNull { it.firestoreKey.equals(key, ignoreCase = true) } ?: OTHER
    }
}

@Serializable
enum class BreakerType(val firestoreKey: String, val shortLabel: String, val displayName: String) {
    STANDARD("standard", "STD", "Standard Thermal-Mag"),
    GFCI("gfci", "GFCI", "GFCI Ground-Fault"),
    AFCI("afci", "AFCI", "AFCI Arc-Fault"),
    DUAL_FUNCTION("dual_function", "DF", "Dual-Function AFCI/GFCI"),
    MAIN("main", "MAIN", "Main Service Disconnect"),
    SUBPANEL("subpanel", "SUB", "Subpanel Feeder"),
    ;

    @get:StringRes
    val displayNameRes: Int
        get() = when (this) {
            STANDARD -> R.string.breaker_type_standard_name
            GFCI -> R.string.breaker_type_gfci_name
            AFCI -> R.string.breaker_type_afci_name
            DUAL_FUNCTION -> R.string.breaker_type_dual_function_name
            MAIN -> R.string.breaker_type_main_name
            SUBPANEL -> R.string.breaker_type_subpanel_name
        }

    companion object {
        fun fromKey(key: String?): BreakerType =
            entries.firstOrNull { it.firestoreKey.equals(key, ignoreCase = true) } ?: STANDARD
    }
}

@Serializable
enum class BreakerStatus(val label: String) {
    ON("ON"),
    OFF("OFF"),
    TRIPPED("TRIPPED"),
    ;

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            ON -> R.string.breaker_status_on
            OFF -> R.string.breaker_status_off
            TRIPPED -> R.string.breaker_status_tripped
        }

    fun nextCycle(): BreakerStatus = when (this) {
        ON -> OFF
        OFF -> TRIPPED
        TRIPPED -> ON
    }

    companion object {
        fun fromName(name: String?): BreakerStatus =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: ON
    }
}

@Serializable
data class RoomZone(
    val id: String,
    val name: String,
    val zoneType: ZoneType,
    val floorLabel: String = "",
    val colorHex: String = zoneType.defaultColorHex,
    val sortOrder: Int = 0,
    val notes: String = "",
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Serializable
data class StorageBin(
    val id: String,
    val roomId: String,
    val label: String,
    val codeTag: String,
    val shelfPosition: String = "",
    val category: String = "General",
    val qrPayload: String = "cratepin://bin/$id",
    val photoPath: String? = null,
    val isFragile: Boolean = false,
    val isSeasonal: Boolean = false,
    val isPinnedToWidget: Boolean = false,
    val notes: String = "",
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Serializable
data class InventoryItem(
    val id: String,
    val binId: String,
    val name: String,
    val category: String = "General",
    val quantity: Int = 1,
    val replacementValueCents: Long = 0L,
    val brand: String = "",
    val modelNumber: String = "",
    val serialNumber: String = "",
    val tagsCsv: String = "",
    val pinX: Float? = null,
    val pinY: Float? = null,
    val pinLabel: String = "",
    val photoPath: String? = null,
    val notes: String = "",
    val createdAtMs: Long,
    val updatedAtMs: Long,
) {
    val totalValueCents: Long
        get() = ValueFormatter.safeMultiply(replacementValueCents.coerceAtLeast(0L), quantity.coerceAtLeast(0).toLong())

    val hasPin: Boolean
        get() = pinX != null && pinY != null

    val tagList: List<String>
        get() = tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}

@Serializable
data class BreakerPanel(
    val id: String,
    val name: String,
    val locationLabel: String = "",
    val mainAmperage: Int = 200,
    val photoPath: String? = null,
    val notes: String = "",
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Serializable
data class CircuitBreaker(
    val id: String,
    val panelId: String,
    val panelName: String,
    val slotNumber: Int,
    val label: String,
    val amperage: Int = 20,
    val voltage: Int = 120,
    val poleCount: Int = 1,
    val breakerType: BreakerType = BreakerType.STANDARD,
    val status: BreakerStatus = BreakerStatus.ON,
    val roomId: String? = null,
    val isCritical: Boolean = false,
    val pinX: Float? = null,
    val pinY: Float? = null,
    val notes: String = "",
    val createdAtMs: Long,
    val updatedAtMs: Long,
) {
    val hasPin: Boolean
        get() = pinX != null && pinY != null
}

enum class PinTone {
    CYAN,
    AMBER,
    CRIMSON,
    EMERALD,
}

data class PinPoint(
    val id: String,
    val x: Float,
    val y: Float,
    val badgeText: String,
    val title: String,
    val subtitle: String,
    val tone: PinTone,
    val isSelected: Boolean = false,
)

data class VaultSummaryStats(
    val totalRooms: Int = 0,
    val totalBins: Int = 0,
    val totalItems: Int = 0,
    val totalItemUnits: Int = 0,
    val totalInsuredValueCents: Long = 0L,
    val totalPanels: Int = 0,
    val totalBreakers: Int = 0,
    val trippedBreakerCount: Int = 0,
    val lastActivityMs: Long = 0L,
)

sealed interface UnifiedSearchResult {
    val stableId: String
    val title: String
    val subtitle: String
    val badge: String

    data class BinMatch(val bin: StorageBin, val roomName: String, val itemCount: Int) : UnifiedSearchResult {
        override val stableId: String = "bin:${bin.id}"
        override val title: String = bin.label
        override val subtitle: String = "$roomName · $itemCount items"
        override val badge: String = bin.codeTag
    }

    data class ItemMatch(val item: InventoryItem, val bin: StorageBin?, val roomName: String) : UnifiedSearchResult {
        override val stableId: String = "item:${item.id}"
        override val title: String = item.name
        override val subtitle: String =
            listOfNotNull(
                bin?.label,
                roomName.takeIf { it.isNotBlank() },
                item.modelNumber.takeIf { it.isNotBlank() }?.let { "Mod: $it" },
            ).joinToString(" · ")
        override val badge: String = bin?.codeTag ?: item.category
    }

    data class BreakerMatch(val breaker: CircuitBreaker, val roomName: String) : UnifiedSearchResult {
        override val stableId: String = "breaker:${breaker.id}"
        override val title: String = breaker.label
        override val subtitle: String =
            "${breaker.panelName} · Slot ${breaker.slotNumber}" +
                if (roomName.isNotBlank()) " · $roomName" else ""
        override val badge: String = "${breaker.amperage}A ${breaker.breakerType.shortLabel}"
    }
}

object ValueFormatter {
    fun safeMultiply(a: Long, b: Long): Long {
        if (a <= 0L || b <= 0L) return 0L
        return if (a > Long.MAX_VALUE / b) Long.MAX_VALUE else a * b
    }

    fun safeAdd(a: Long, b: Long): Long {
        val safeA = a.coerceAtLeast(0L)
        val safeB = b.coerceAtLeast(0L)
        return if (safeA > Long.MAX_VALUE - safeB) Long.MAX_VALUE else safeA + safeB
    }

    fun formatCurrencyCents(cents: Long): String {
        val safeCents = cents.coerceAtLeast(0L)
        val dollars = safeCents / 100L
        val rem = (safeCents % 100L).toInt()
        val withCommas =
            dollars
                .toString()
                .reversed()
                .chunked(3)
                .joinToString(",")
                .reversed()
        return if (rem == 0) {
            "$$withCommas"
        } else {
            "$$withCommas.${rem.toString().padStart(2, '0')}"
        }
    }
}
