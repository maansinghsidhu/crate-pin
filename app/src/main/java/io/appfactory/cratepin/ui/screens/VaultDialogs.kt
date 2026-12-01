package io.appfactory.cratepin.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import io.appfactory.cratepin.domain.model.InventoryItem
import io.appfactory.cratepin.domain.model.RoomZone
import io.appfactory.cratepin.domain.model.StorageBin
import io.appfactory.cratepin.domain.model.ZoneType
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateRoomDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, zoneType: ZoneType, floor: String, notes: String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var zoneType by rememberSaveable { mutableStateOf(ZoneType.BASEMENT) }
    var floor by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .padding(horizontal = 20.dp)
            .widthIn(max = 520.dp)
            .imePadding(),
        title = { Text("New Storage Room / Zone") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Room Name (e.g. Garage East)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Zone Type", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ZoneType.entries.take(8).forEach { z ->
                        FilterChip(selected = zoneType == z, onClick = { zoneType = z }, label = { Text(z.label) })
                    }
                }
                OutlinedTextField(
                    value = floor,
                    onValueChange = { floor = it },
                    label = { Text("Floor / Level (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(name, zoneType, floor, notes)
                    onDismiss()
                },
                enabled = name.isNotBlank(),
            ) { Text("Save Room") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun BinEditorDialog(
    existingBin: StorageBin?,
    rooms: List<RoomZone>,
    initialRoomId: String?,
    onDismiss: () -> Unit,
    onSave: (
        roomId: String,
        label: String,
        codeTag: String,
        shelf: String,
        category: String,
        isFragile: Boolean,
        isSeasonal: Boolean,
        isPinned: Boolean,
        notes: String,
    ) -> Unit,
) {
    var selectedRoomId by rememberSaveable(existingBin?.id) {
        mutableStateOf(existingBin?.roomId ?: initialRoomId ?: rooms.firstOrNull()?.id.orEmpty())
    }
    var label by rememberSaveable(existingBin?.id) { mutableStateOf(existingBin?.label.orEmpty()) }
    var codeTag by rememberSaveable(existingBin?.id) { mutableStateOf(existingBin?.codeTag.orEmpty()) }
    var shelf by rememberSaveable(existingBin?.id) { mutableStateOf(existingBin?.shelfPosition.orEmpty()) }
    var category by rememberSaveable(existingBin?.id) { mutableStateOf(existingBin?.category ?: "General") }
    var isFragile by rememberSaveable(existingBin?.id) { mutableStateOf(existingBin?.isFragile ?: false) }
    var isSeasonal by rememberSaveable(existingBin?.id) { mutableStateOf(existingBin?.isSeasonal ?: false) }
    var isPinned by rememberSaveable(existingBin?.id) { mutableStateOf(existingBin?.isPinnedToWidget ?: false) }
    var notes by rememberSaveable(existingBin?.id) { mutableStateOf(existingBin?.notes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .padding(horizontal = 20.dp)
            .widthIn(max = 520.dp)
            .imePadding(),
        title = { Text(if (existingBin == null) "New Storage Bin / Tote" else "Edit Storage Bin") },
        text = {
            BinEditorFormContent(
                rooms = rooms,
                selectedRoomId = selectedRoomId,
                onSelectRoom = { selectedRoomId = it },
                label = label,
                onLabelChange = { label = it },
                codeTag = codeTag,
                onCodeTagChange = { codeTag = it },
                shelf = shelf,
                onShelfChange = { shelf = it },
                category = category,
                onCategoryChange = { category = it },
                isFragile = isFragile,
                onFragileChange = { isFragile = it },
                isSeasonal = isSeasonal,
                onSeasonalChange = { isSeasonal = it },
                isPinned = isPinned,
                onPinnedChange = { isPinned = it },
                notes = notes,
                onNotesChange = { notes = it },
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(selectedRoomId, label, codeTag, shelf, category, isFragile, isSeasonal, isPinned, notes)
                    onDismiss()
                },
                enabled = label.isNotBlank() && selectedRoomId.isNotBlank(),
            ) { Text("Save Bin") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun BinEditorFormContent(
    rooms: List<RoomZone>,
    selectedRoomId: String,
    onSelectRoom: (String) -> Unit,
    label: String,
    onLabelChange: (String) -> Unit,
    codeTag: String,
    onCodeTagChange: (String) -> Unit,
    shelf: String,
    onShelfChange: (String) -> Unit,
    category: String,
    onCategoryChange: (String) -> Unit,
    isFragile: Boolean,
    onFragileChange: (Boolean) -> Unit,
    isSeasonal: Boolean,
    onSeasonalChange: (Boolean) -> Unit,
    isPinned: Boolean,
    onPinnedChange: (Boolean) -> Unit,
    notes: String,
    onNotesChange: (String) -> Unit,
) {
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RoomPickerRow(rooms = rooms, selectedRoomId = selectedRoomId, onSelect = onSelectRoom)
        OutlinedTextField(
            value = label,
            onValueChange = onLabelChange,
            label = { Text("Bin / Tote Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = codeTag,
            onValueChange = onCodeTagChange,
            label = { Text("Code Tag (auto if blank)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = shelf,
                onValueChange = onShelfChange,
                label = { Text("Shelf / Bay") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = category,
                onValueChange = onCategoryChange,
                label = { Text("Category") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
        DialogCheckRow("Fragile contents", isFragile, onFragileChange)
        DialogCheckRow("Seasonal rotation", isSeasonal, onSeasonalChange)
        DialogCheckRow("Pin to Glance Home Widget", isPinned, onPinnedChange)
        OutlinedTextField(
            value = notes,
            onValueChange = onNotesChange,
            label = { Text("Notes") },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoomPickerRow(rooms: List<RoomZone>, selectedRoomId: String, onSelect: (String) -> Unit) {
    if (rooms.isEmpty()) return
    Text("Room / Location", style = MaterialTheme.typography.labelLarge)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        rooms.forEach { room ->
            FilterChip(
                selected = selectedRoomId == room.id,
                onClick = { onSelect(room.id) },
                label = { Text(room.name) },
            )
        }
    }
}

@Composable
fun ItemEditorDialog(
    existingItem: InventoryItem?,
    pinCoords: Pair<Float, Float>?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        category: String,
        qty: Int,
        valueCents: Long,
        brand: String,
        model: String,
        serial: String,
        tags: String,
        notes: String,
    ) -> Unit,
) {
    var name by rememberSaveable(existingItem?.id) { mutableStateOf(existingItem?.name.orEmpty()) }
    var category by rememberSaveable(existingItem?.id) { mutableStateOf(existingItem?.category ?: "General") }
    var qtyText by rememberSaveable(existingItem?.id) { mutableStateOf((existingItem?.quantity ?: 1).toString()) }
    val initialDollars =
        existingItem?.replacementValueCents?.takeIf { it > 0L }?.let {
            String.format(Locale.US, "%.2f", it / 100.0)
        }.orEmpty()
    var valueText by rememberSaveable(existingItem?.id) { mutableStateOf(initialDollars) }
    var brand by rememberSaveable(existingItem?.id) { mutableStateOf(existingItem?.brand.orEmpty()) }
    var model by rememberSaveable(existingItem?.id) { mutableStateOf(existingItem?.modelNumber.orEmpty()) }
    var serial by rememberSaveable(existingItem?.id) { mutableStateOf(existingItem?.serialNumber.orEmpty()) }
    var tags by rememberSaveable(existingItem?.id) { mutableStateOf(existingItem?.tagsCsv.orEmpty()) }
    var notes by rememberSaveable(existingItem?.id) { mutableStateOf(existingItem?.notes.orEmpty()) }

    val normalizedPrice = valueText.replace("$", "").replace(",", "").replace(" ", "").trim()
    val parsedPrice = normalizedPrice.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
    val isPriceInvalid = normalizedPrice.isNotEmpty() && parsedPrice == null

    val dialogTitle =
        (if (existingItem == null) "Add Item" else "Edit Item") +
            pinCoords?.let {
                " · Pin (${String.format(Locale.US, "%.2f, %.2f", it.first, it.second)})"
            }.orEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .padding(horizontal = 20.dp)
            .widthIn(max = 520.dp)
            .imePadding(),
        title = { Text(dialogTitle) },
        text = {
            ItemEditorFormContent(
                name = name,
                onNameChange = { name = it },
                qtyText = qtyText,
                onQtyChange = { qtyText = it.filter(Char::isDigit) },
                valueText = valueText,
                onValueChange = { valueText = it },
                isPriceInvalid = isPriceInvalid,
                category = category,
                onCategoryChange = { category = it },
                brand = brand,
                onBrandChange = { brand = it },
                model = model,
                onModelChange = { model = it },
                serial = serial,
                onSerialChange = { serial = it },
                tags = tags,
                onTagsChange = { tags = it },
                notes = notes,
                onNotesChange = { notes = it },
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val qty = qtyText.toIntOrNull()?.coerceIn(1, 9999) ?: 1
                    val cents = ((parsedPrice ?: 0.0) * 100.0).toLong().coerceAtLeast(0L)
                    onSave(name, category, qty, cents, brand, model, serial, tags, notes)
                    onDismiss()
                },
                enabled = name.isNotBlank() && !isPriceInvalid,
            ) { Text("Save Item") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun ItemEditorFormContent(
    name: String,
    onNameChange: (String) -> Unit,
    qtyText: String,
    onQtyChange: (String) -> Unit,
    valueText: String,
    onValueChange: (String) -> Unit,
    isPriceInvalid: Boolean,
    category: String,
    onCategoryChange: (String) -> Unit,
    brand: String,
    onBrandChange: (String) -> Unit,
    model: String,
    onModelChange: (String) -> Unit,
    serial: String,
    onSerialChange: (String) -> Unit,
    tags: String,
    onTagsChange: (String) -> Unit,
    notes: String,
    onNotesChange: (String) -> Unit,
) {
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ItemBasicFields(
            name = name,
            onNameChange = onNameChange,
            qtyText = qtyText,
            onQtyChange = onQtyChange,
            valueText = valueText,
            onValueChange = onValueChange,
            isPriceInvalid = isPriceInvalid,
            category = category,
            onCategoryChange = onCategoryChange,
        )
        ItemHardwareFields(
            brand = brand,
            onBrandChange = onBrandChange,
            model = model,
            onModelChange = onModelChange,
            serial = serial,
            onSerialChange = onSerialChange,
            tags = tags,
            onTagsChange = onTagsChange,
            notes = notes,
            onNotesChange = onNotesChange,
        )
    }
}

@Composable
private fun ItemBasicFields(
    name: String,
    onNameChange: (String) -> Unit,
    qtyText: String,
    onQtyChange: (String) -> Unit,
    valueText: String,
    onValueChange: (String) -> Unit,
    isPriceInvalid: Boolean,
    category: String,
    onCategoryChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = name,
        onValueChange = onNameChange,
        label = { Text("Item Name") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = qtyText,
            onValueChange = onQtyChange,
            label = { Text("Qty") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(0.38f),
        )
        OutlinedTextField(
            value = valueText,
            onValueChange = onValueChange,
            label = { Text("Replacement $") },
            isError = isPriceInvalid,
            supportingText = if (isPriceInvalid) {
                { Text("Enter a valid amount (e.g. 49.99)") }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(0.62f),
        )
    }
    OutlinedTextField(
        value = category,
        onValueChange = onCategoryChange,
        label = { Text("Category") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ItemHardwareFields(
    brand: String,
    onBrandChange: (String) -> Unit,
    model: String,
    onModelChange: (String) -> Unit,
    serial: String,
    onSerialChange: (String) -> Unit,
    tags: String,
    onTagsChange: (String) -> Unit,
    notes: String,
    onNotesChange: (String) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = brand,
            onValueChange = onBrandChange,
            label = { Text("Brand") },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = model,
            onValueChange = onModelChange,
            label = { Text("Model #") },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
    }
    OutlinedTextField(
        value = serial,
        onValueChange = onSerialChange,
        label = { Text("Serial Number") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = tags,
        onValueChange = onTagsChange,
        label = { Text("Tags (comma separated)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = notes,
        onValueChange = onNotesChange,
        label = { Text("Notes") },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun DialogCheckRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = onCheckedChange,
            )
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
    }
}
