package io.appfactory.cratepin.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import io.appfactory.cratepin.domain.model.BreakerPanel
import io.appfactory.cratepin.domain.model.BreakerStatus
import io.appfactory.cratepin.domain.model.BreakerType
import io.appfactory.cratepin.domain.model.CircuitBreaker
import io.appfactory.cratepin.domain.model.InventoryItem
import io.appfactory.cratepin.domain.model.RoomZone
import io.appfactory.cratepin.domain.model.StorageBin
import io.appfactory.cratepin.domain.model.ZoneType

@Entity(tableName = "rooms")
data class RoomZoneEntity(
    @PrimaryKey val id: String,
    val name: String,
    val zoneTypeKey: String,
    val floorLabel: String,
    val colorHex: String,
    val sortOrder: Int,
    val notes: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Entity(
    tableName = "bins",
    indices = [
        Index(value = ["roomId"]),
        Index(value = ["qrPayload"]),
    ],
)
data class StorageBinEntity(
    @PrimaryKey val id: String,
    val roomId: String,
    val label: String,
    val codeTag: String,
    val shelfPosition: String,
    val category: String,
    val qrPayload: String,
    val photoPath: String?,
    val isFragile: Boolean,
    val isSeasonal: Boolean,
    val isPinnedToWidget: Boolean,
    val notes: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Entity(
    tableName = "items",
    indices = [
        Index(value = ["binId"]),
    ],
)
data class InventoryItemEntity(
    @PrimaryKey val id: String,
    val binId: String,
    val name: String,
    val category: String,
    val quantity: Int,
    val replacementValueCents: Long,
    val brand: String,
    val modelNumber: String,
    val serialNumber: String,
    val tagsCsv: String,
    val pinX: Float?,
    val pinY: Float?,
    val pinLabel: String,
    val photoPath: String?,
    val notes: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Entity(tableName = "breaker_panels")
data class BreakerPanelEntity(
    @PrimaryKey val id: String,
    val name: String,
    val locationLabel: String,
    val mainAmperage: Int,
    val photoPath: String?,
    val notes: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Entity(
    tableName = "breakers",
    indices = [
        Index(value = ["panelId"]),
        Index(value = ["roomId"]),
    ],
)
data class CircuitBreakerEntity(
    @PrimaryKey val id: String,
    val panelId: String,
    val panelName: String,
    val slotNumber: Int,
    val label: String,
    val amperage: Int,
    val voltage: Int,
    val poleCount: Int,
    val breakerTypeKey: String,
    val statusName: String,
    val roomId: String?,
    val isCritical: Boolean,
    val pinX: Float?,
    val pinY: Float?,
    val notes: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

fun RoomZoneEntity.toDomain(): RoomZone = RoomZone(
    id = id,
    name = name,
    zoneType = ZoneType.fromKey(zoneTypeKey),
    floorLabel = floorLabel,
    colorHex = colorHex,
    sortOrder = sortOrder,
    notes = notes,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs,
)

fun RoomZone.toEntity(): RoomZoneEntity = RoomZoneEntity(
    id = id,
    name = name,
    zoneTypeKey = zoneType.firestoreKey,
    floorLabel = floorLabel,
    colorHex = colorHex,
    sortOrder = sortOrder,
    notes = notes,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs,
)

fun StorageBinEntity.toDomain(): StorageBin = StorageBin(
    id = id,
    roomId = roomId,
    label = label,
    codeTag = codeTag,
    shelfPosition = shelfPosition,
    category = category,
    qrPayload = qrPayload,
    photoPath = photoPath,
    isFragile = isFragile,
    isSeasonal = isSeasonal,
    isPinnedToWidget = isPinnedToWidget,
    notes = notes,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs,
)

fun StorageBin.toEntity(): StorageBinEntity = StorageBinEntity(
    id = id,
    roomId = roomId,
    label = label,
    codeTag = codeTag,
    shelfPosition = shelfPosition,
    category = category,
    qrPayload = qrPayload,
    photoPath = photoPath,
    isFragile = isFragile,
    isSeasonal = isSeasonal,
    isPinnedToWidget = isPinnedToWidget,
    notes = notes,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs,
)

private fun Float?.sanitizePinCoord(): Float? = this?.takeIf { it.isFinite() }?.coerceIn(0f, 1f)

fun InventoryItemEntity.toDomain(): InventoryItem = InventoryItem(
    id = id,
    binId = binId,
    name = name,
    category = category,
    quantity = quantity,
    replacementValueCents = replacementValueCents,
    brand = brand,
    modelNumber = modelNumber,
    serialNumber = serialNumber,
    tagsCsv = tagsCsv,
    pinX = pinX.sanitizePinCoord(),
    pinY = pinY.sanitizePinCoord(),
    pinLabel = pinLabel,
    photoPath = photoPath,
    notes = notes,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs,
)

fun InventoryItem.toEntity(): InventoryItemEntity = InventoryItemEntity(
    id = id,
    binId = binId,
    name = name,
    category = category,
    quantity = quantity,
    replacementValueCents = replacementValueCents,
    brand = brand,
    modelNumber = modelNumber,
    serialNumber = serialNumber,
    tagsCsv = tagsCsv,
    pinX = pinX.sanitizePinCoord(),
    pinY = pinY.sanitizePinCoord(),
    pinLabel = pinLabel,
    photoPath = photoPath,
    notes = notes,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs,
)

fun BreakerPanelEntity.toDomain(): BreakerPanel = BreakerPanel(
    id = id,
    name = name,
    locationLabel = locationLabel,
    mainAmperage = mainAmperage,
    photoPath = photoPath,
    notes = notes,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs,
)

fun BreakerPanel.toEntity(): BreakerPanelEntity = BreakerPanelEntity(
    id = id,
    name = name,
    locationLabel = locationLabel,
    mainAmperage = mainAmperage,
    photoPath = photoPath,
    notes = notes,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs,
)

fun CircuitBreakerEntity.toDomain(): CircuitBreaker = CircuitBreaker(
    id = id,
    panelId = panelId,
    panelName = panelName,
    slotNumber = slotNumber,
    label = label,
    amperage = amperage,
    voltage = voltage,
    poleCount = poleCount,
    breakerType = BreakerType.fromKey(breakerTypeKey),
    status = BreakerStatus.fromName(statusName),
    roomId = roomId,
    isCritical = isCritical,
    pinX = pinX.sanitizePinCoord(),
    pinY = pinY.sanitizePinCoord(),
    notes = notes,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs,
)

fun CircuitBreaker.toEntity(): CircuitBreakerEntity = CircuitBreakerEntity(
    id = id,
    panelId = panelId,
    panelName = panelName,
    slotNumber = slotNumber,
    label = label,
    amperage = amperage,
    voltage = voltage,
    poleCount = poleCount,
    breakerTypeKey = breakerType.firestoreKey,
    statusName = status.name,
    roomId = roomId,
    isCritical = isCritical,
    pinX = pinX.sanitizePinCoord(),
    pinY = pinY.sanitizePinCoord(),
    notes = notes,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs,
)
