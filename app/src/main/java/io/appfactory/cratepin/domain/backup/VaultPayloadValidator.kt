package io.appfactory.cratepin.domain.backup

import io.appfactory.cratepin.domain.model.BreakerPanel
import io.appfactory.cratepin.domain.model.CircuitBreaker
import io.appfactory.cratepin.domain.model.InventoryItem
import io.appfactory.cratepin.domain.model.RoomZone
import io.appfactory.cratepin.domain.model.StorageBin

private const val MAX_REPLACEMENT_CENTS = 1_000_000_000_00L

internal fun validateVaultBackupPayload(payload: VaultBackupPayload): VaultBackupPayload {
    require(payload.tenantId == "crate-pin") {
        "Archive tenant '${payload.tenantId}' does not match CratePin."
    }
    require(payload.schemaVersion >= 1) {
        "Unsupported backup schemaVersion: ${payload.schemaVersion}."
    }
    require(payload.rooms.size <= EncryptedVaultCodec.MAX_ROOMS) {
        "Room count exceeds limit (${EncryptedVaultCodec.MAX_ROOMS})."
    }
    require(payload.bins.size <= EncryptedVaultCodec.MAX_BINS) {
        "Bin count exceeds limit (${EncryptedVaultCodec.MAX_BINS})."
    }
    require(payload.items.size <= EncryptedVaultCodec.MAX_ITEMS) {
        "Item count exceeds limit (${EncryptedVaultCodec.MAX_ITEMS})."
    }
    require(payload.panels.size <= EncryptedVaultCodec.MAX_PANELS) {
        "Panel count exceeds limit (${EncryptedVaultCodec.MAX_PANELS})."
    }
    require(payload.breakers.size <= EncryptedVaultCodec.MAX_BREAKERS) {
        "Breaker count exceeds limit (${EncryptedVaultCodec.MAX_BREAKERS})."
    }
    require(payload.embeddedPhotosBase64.size <= EncryptedVaultCodec.MAX_PHOTOS) {
        "Photo count exceeds limit (${EncryptedVaultCodec.MAX_PHOTOS})."
    }
    val roomIds = validateRooms(payload.rooms)
    val binIds = validateBins(payload.bins, roomIds)
    val sanitizedItems = validateAndSanitizeItems(payload.items, binIds)
    val (panelIds, sanitizedPanels) = validateAndSanitizePanels(payload.panels)
    val sanitizedBreakers = validateAndSanitizeBreakers(payload.breakers, panelIds, roomIds)
    validateEmbeddedPhotos(payload.embeddedPhotosBase64)
    return payload.copy(
        items = sanitizedItems,
        panels = sanitizedPanels,
        breakers = sanitizedBreakers,
    )
}

private fun validateRooms(rooms: List<RoomZone>): Set<String> {
    val ids = HashSet<String>(rooms.size)
    for (room in rooms) {
        requireUniqueId(room.id, ids, "room")
        requireBoundedText(room.name, "room.name", allowBlank = false)
        requireBoundedText(room.floorLabel, "room.floorLabel")
        requireBoundedText(room.colorHex, "room.colorHex")
        requireBoundedText(room.notes, "room.notes")
    }
    return ids
}

private fun validateBins(bins: List<StorageBin>, roomIds: Set<String>): Set<String> {
    val ids = HashSet<String>(bins.size)
    for (bin in bins) {
        requireUniqueId(bin.id, ids, "bin")
        require(bin.roomId.isNotBlank() && bin.roomId in roomIds) {
            "Bin '${bin.id}' references unknown room '${bin.roomId}'."
        }
        requireBoundedText(bin.label, "bin.label", allowBlank = false)
        requireBoundedText(bin.codeTag, "bin.codeTag")
        requireBoundedText(bin.shelfPosition, "bin.shelfPosition")
        requireBoundedText(bin.category, "bin.category")
        requireBoundedText(bin.qrPayload, "bin.qrPayload")
        requireBoundedText(bin.photoPath, "bin.photoPath")
        requireBoundedText(bin.notes, "bin.notes")
    }
    return ids
}

private fun validateAndSanitizeItems(items: List<InventoryItem>, binIds: Set<String>): List<InventoryItem> {
    val ids = HashSet<String>(items.size)
    return items.map { item ->
        requireUniqueId(item.id, ids, "item")
        require(item.binId.isNotBlank() && item.binId in binIds) {
            "Item '${item.id}' references unknown bin '${item.binId}'."
        }
        requireBoundedText(item.name, "item.name", allowBlank = false)
        requireBoundedText(item.category, "item.category")
        requireBoundedText(item.brand, "item.brand")
        requireBoundedText(item.modelNumber, "item.modelNumber")
        requireBoundedText(item.serialNumber, "item.serialNumber")
        requireBoundedText(item.tagsCsv, "item.tagsCsv")
        requireBoundedText(item.pinLabel, "item.pinLabel")
        requireBoundedText(item.photoPath, "item.photoPath")
        requireBoundedText(item.notes, "item.notes")
        item.copy(
            quantity = item.quantity.coerceIn(0, 999_999),
            replacementValueCents = item.replacementValueCents.coerceIn(0L, MAX_REPLACEMENT_CENTS),
            pinX = item.pinX.sanitizePinCoord(),
            pinY = item.pinY.sanitizePinCoord(),
        )
    }
}

private fun validateAndSanitizePanels(panels: List<BreakerPanel>): Pair<Set<String>, List<BreakerPanel>> {
    val ids = HashSet<String>(panels.size)
    val sanitized = panels.map { panel ->
        requireUniqueId(panel.id, ids, "panel")
        requireBoundedText(panel.name, "panel.name", allowBlank = false)
        requireBoundedText(panel.locationLabel, "panel.locationLabel")
        requireBoundedText(panel.photoPath, "panel.photoPath")
        requireBoundedText(panel.notes, "panel.notes")
        panel.copy(mainAmperage = panel.mainAmperage.coerceIn(1, 5_000))
    }
    return ids to sanitized
}

private fun validateAndSanitizeBreakers(
    breakers: List<CircuitBreaker>,
    panelIds: Set<String>,
    roomIds: Set<String>,
): List<CircuitBreaker> {
    val ids = HashSet<String>(breakers.size)
    return breakers.map { breaker ->
        requireUniqueId(breaker.id, ids, "breaker")
        require(breaker.panelId.isNotBlank() && breaker.panelId in panelIds) {
            "Breaker '${breaker.id}' references unknown panel '${breaker.panelId}'."
        }
        breaker.roomId?.let { rId ->
            require(rId.isNotBlank() && rId in roomIds) {
                "Breaker '${breaker.id}' references unknown room '$rId'."
            }
        }
        requireBoundedText(breaker.label, "breaker.label", allowBlank = false)
        requireBoundedText(breaker.panelName, "breaker.panelName")
        requireBoundedText(breaker.notes, "breaker.notes")
        breaker.copy(
            slotNumber = breaker.slotNumber.coerceIn(1, 500),
            amperage = breaker.amperage.coerceIn(1, 2_000),
            voltage = breaker.voltage.coerceIn(1, 1_000),
            poleCount = breaker.poleCount.coerceIn(1, 6),
            pinX = breaker.pinX.sanitizePinCoord(),
            pinY = breaker.pinY.sanitizePinCoord(),
        )
    }
}

private fun validateEmbeddedPhotos(photos: Map<String, String>) {
    var totalChars = 0L
    for ((key, encoded) in photos) {
        require(key.isNotBlank() && key.length <= EncryptedVaultCodec.MAX_PHOTO_KEY_LENGTH) {
            "Invalid embedded photo key."
        }
        require(encoded.length <= EncryptedVaultCodec.MAX_PHOTO_BASE64_LENGTH) {
            "Embedded photo '$key' exceeds maximum size."
        }
        totalChars += encoded.length.toLong()
        require(totalChars <= EncryptedVaultCodec.MAX_TOTAL_PHOTO_BASE64_LENGTH) {
            "Total embedded photo data exceeds maximum archive size."
        }
    }
}

private fun requireUniqueId(id: String, seen: MutableSet<String>, kind: String) {
    require(id.isNotBlank() && id.length <= EncryptedVaultCodec.MAX_ID_LENGTH) {
        "Invalid $kind id."
    }
    require(seen.add(id)) {
        "Duplicate $kind id: '$id'."
    }
}

private fun requireBoundedText(value: String?, field: String, allowBlank: Boolean = true) {
    if (value == null) {
        require(allowBlank) { "Invalid or missing $field." }
        return
    }
    require((allowBlank || value.isNotBlank()) && value.length <= EncryptedVaultCodec.MAX_STRING_LENGTH) {
        "Invalid or oversized $field."
    }
}

private fun Float?.sanitizePinCoord(): Float? = this?.takeIf { it.isFinite() }?.coerceIn(0f, 1f)
