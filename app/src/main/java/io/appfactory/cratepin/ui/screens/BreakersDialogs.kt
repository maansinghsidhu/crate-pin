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
import androidx.compose.runtime.mutableIntStateOf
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
import io.appfactory.cratepin.domain.model.BreakerStatus
import io.appfactory.cratepin.domain.model.BreakerType
import io.appfactory.cratepin.domain.model.CircuitBreaker
import io.appfactory.cratepin.domain.model.RoomZone
import java.util.Locale

@Composable
fun CreatePanelDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, location: String, mainAmps: Int, notes: String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var location by rememberSaveable { mutableStateOf("") }
    var ampsText by rememberSaveable { mutableStateOf("200") }
    var notes by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .padding(horizontal = 20.dp)
            .widthIn(max = 520.dp)
            .imePadding(),
        title = { Text("New Circuit Breaker Panel") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Panel Name (e.g. Main 200A Panel)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Wall / Room Location") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = ampsText,
                    onValueChange = { ampsText = it.filter(Char::isDigit) },
                    label = { Text("Main Service Rating (Amps)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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
                    val amps = ampsText.toIntOrNull()?.coerceIn(30, 600) ?: 200
                    onSave(name, location, amps, notes)
                    onDismiss()
                },
                enabled = name.isNotBlank(),
            ) { Text("Save Panel") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun BreakerEditorDialog(
    existing: CircuitBreaker?,
    nextSlotSuggestion: Int,
    rooms: List<RoomZone>,
    pinCoords: Pair<Float, Float>?,
    defaultVoltage: Int = 120,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onSave: (
        slot: Int,
        label: String,
        amps: Int,
        volts: Int,
        poles: Int,
        type: BreakerType,
        status: BreakerStatus,
        roomId: String?,
        isCritical: Boolean,
        notes: String,
    ) -> Unit,
) {
    var slotText by rememberSaveable(existing?.id) {
        mutableStateOf((existing?.slotNumber ?: nextSlotSuggestion).toString())
    }
    var label by rememberSaveable(existing?.id) { mutableStateOf(existing?.label.orEmpty()) }
    var ampsText by rememberSaveable(existing?.id) { mutableStateOf((existing?.amperage ?: 20).toString()) }
    var voltage by rememberSaveable(existing?.id) { mutableIntStateOf(existing?.voltage ?: defaultVoltage) }
    var poles by rememberSaveable(existing?.id) { mutableIntStateOf(existing?.poleCount ?: 1) }
    var type by rememberSaveable(existing?.id) { mutableStateOf(existing?.breakerType ?: BreakerType.STANDARD) }
    var status by rememberSaveable(existing?.id) { mutableStateOf(existing?.status ?: BreakerStatus.ON) }
    var roomId by rememberSaveable(existing?.id) { mutableStateOf(existing?.roomId) }
    var isCritical by rememberSaveable(existing?.id) { mutableStateOf(existing?.isCritical ?: false) }
    var notes by rememberSaveable(existing?.id) { mutableStateOf(existing?.notes.orEmpty()) }

    val titleText =
        (if (existing == null) "Add Circuit Breaker" else "Edit Breaker #${existing.slotNumber}") +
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
        title = { Text(titleText) },
        text = {
            BreakerEditorFormContent(
                slotText = slotText,
                onSlotChange = { slotText = it.filter(Char::isDigit) },
                ampsText = ampsText,
                onAmpsChange = { ampsText = it.filter(Char::isDigit) },
                label = label,
                onLabelChange = { label = it },
                voltage = voltage,
                poles = poles,
                type = type,
                status = status,
                onSelectVoltagePoles = { v, p ->
                    voltage = v
                    poles = p
                },
                onSelectType = { type = it },
                onSelectStatus = { status = it },
                rooms = rooms,
                roomId = roomId,
                onSelectRoom = { roomId = it },
                isCritical = isCritical,
                onCriticalChange = { isCritical = it },
                notes = notes,
                onNotesChange = { notes = it },
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val slot = slotText.toIntOrNull()?.coerceIn(1, 200) ?: 1
                    val amps = ampsText.toIntOrNull()?.coerceIn(5, 400) ?: 20
                    onSave(slot, label, amps, voltage, poles, type, status, roomId, isCritical, notes)
                    onDismiss()
                },
                enabled = label.isNotBlank(),
            ) { Text("Save Breaker") }
        },
        dismissButton = {
            BreakerDialogDismissButtons(onDelete = onDelete, onDismiss = onDismiss)
        },
    )
}

@Composable
private fun BreakerEditorFormContent(
    slotText: String,
    onSlotChange: (String) -> Unit,
    ampsText: String,
    onAmpsChange: (String) -> Unit,
    label: String,
    onLabelChange: (String) -> Unit,
    voltage: Int,
    poles: Int,
    type: BreakerType,
    status: BreakerStatus,
    onSelectVoltagePoles: (Int, Int) -> Unit,
    onSelectType: (BreakerType) -> Unit,
    onSelectStatus: (BreakerStatus) -> Unit,
    rooms: List<RoomZone>,
    roomId: String?,
    onSelectRoom: (String?) -> Unit,
    isCritical: Boolean,
    onCriticalChange: (Boolean) -> Unit,
    notes: String,
    onNotesChange: (String) -> Unit,
) {
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BreakerSlotAndLabelFields(
            slotText = slotText,
            onSlotChange = onSlotChange,
            ampsText = ampsText,
            onAmpsChange = onAmpsChange,
            label = label,
            onLabelChange = onLabelChange,
        )
        BreakerElectricalPickers(
            voltage = voltage,
            poles = poles,
            type = type,
            status = status,
            onSelectVoltagePoles = onSelectVoltagePoles,
            onSelectType = onSelectType,
            onSelectStatus = onSelectStatus,
        )
        BreakerRoomPicker(rooms = rooms, selectedRoomId = roomId, onSelectRoom = onSelectRoom)
        CriticalCircuitCheckRow(isCritical = isCritical, onCheckedChange = onCriticalChange)
        OutlinedTextField(
            value = notes,
            onValueChange = onNotesChange,
            label = { Text("Notes / Wire Gauge") },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun CriticalCircuitCheckRow(isCritical: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .toggleable(
                value = isCritical,
                role = Role.Checkbox,
                onValueChange = onCheckedChange,
            )
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Checkbox(checked = isCritical, onCheckedChange = null)
        Text("Critical circuit (highlight on Glance widget)", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun BreakerDialogDismissButtons(onDelete: (() -> Unit)?, onDismiss: () -> Unit) {
    Row {
        if (onDelete != null) {
            TextButton(onClick = {
                onDelete()
                onDismiss()
            }) { Text("Delete") }
        }
        TextButton(onClick = onDismiss) { Text("Cancel") }
    }
}

@Composable
private fun BreakerSlotAndLabelFields(
    slotText: String,
    onSlotChange: (String) -> Unit,
    ampsText: String,
    onAmpsChange: (String) -> Unit,
    label: String,
    onLabelChange: (String) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = slotText,
            onValueChange = onSlotChange,
            label = { Text("Slot #") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(0.4f),
        )
        OutlinedTextField(
            value = ampsText,
            onValueChange = onAmpsChange,
            label = { Text("Amps") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(0.6f),
        )
    }
    OutlinedTextField(
        value = label,
        onValueChange = onLabelChange,
        label = { Text("Circuit Label (e.g. Kitchen Fridge)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BreakerElectricalPickers(
    voltage: Int,
    poles: Int,
    type: BreakerType,
    status: BreakerStatus,
    onSelectVoltagePoles: (Int, Int) -> Unit,
    onSelectType: (BreakerType) -> Unit,
    onSelectStatus: (BreakerStatus) -> Unit,
) {
    Text("Voltage & Poles", style = MaterialTheme.typography.labelLarge)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = voltage == 120 && poles == 1,
            onClick = { onSelectVoltagePoles(120, 1) },
            label = { Text("120V · 1P") },
        )
        FilterChip(
            selected = voltage == 240 && poles == 2,
            onClick = { onSelectVoltagePoles(240, 2) },
            label = { Text("240V · 2P") },
        )
    }
    Text("Breaker Type", style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BreakerType.entries.forEach { t ->
            FilterChip(selected = type == t, onClick = { onSelectType(t) }, label = { Text(t.shortLabel) })
        }
    }
    Text("Current Status", style = MaterialTheme.typography.labelLarge)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        BreakerStatus.entries.forEach { st ->
            FilterChip(selected = status == st, onClick = { onSelectStatus(st) }, label = { Text(st.label) })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BreakerRoomPicker(rooms: List<RoomZone>, selectedRoomId: String?, onSelectRoom: (String?) -> Unit) {
    if (rooms.isEmpty()) return
    Text("Serves Room (Optional)", style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FilterChip(selected = selectedRoomId == null, onClick = { onSelectRoom(null) }, label = { Text("Unassigned") })
        rooms.forEach { r ->
            FilterChip(selected = selectedRoomId == r.id, onClick = { onSelectRoom(r.id) }, label = { Text(r.name) })
        }
    }
}
