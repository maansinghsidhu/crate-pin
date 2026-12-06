package io.appfactory.cratepin.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ElectricalServices
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.cratepin.R
import io.appfactory.cratepin.domain.model.BreakerPanel
import io.appfactory.cratepin.domain.model.BreakerStatus
import io.appfactory.cratepin.domain.model.CircuitBreaker
import io.appfactory.cratepin.domain.model.PinPoint
import io.appfactory.cratepin.domain.model.PinTone
import io.appfactory.cratepin.platform.ImageBitmapUtils
import io.appfactory.cratepin.ui.BreakerConfig
import io.appfactory.cratepin.ui.BreakerDraft
import io.appfactory.cratepin.ui.BreakerViewMode
import io.appfactory.cratepin.ui.CratePinUiState
import io.appfactory.cratepin.ui.CratePinViewModel
import io.appfactory.cratepin.ui.components.BreakerRockerTile
import io.appfactory.cratepin.ui.components.InteractivePhotoPinCanvas
import io.appfactory.cratepin.ui.components.LoadCenterDiagram
import io.appfactory.cratepin.ui.components.TactileSpecChip
import io.appfactory.cratepin.ui.theme.LocalCratePinColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun BreakersScreen(state: CratePinUiState, viewModel: CratePinViewModel, modifier: Modifier = Modifier) {
    var showCreatePanel by rememberSaveable { mutableStateOf(false) }
    var showAddBreaker by rememberSaveable { mutableStateOf(false) }
    var editingBreakerId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingPinX by rememberSaveable { mutableStateOf<Float?>(null) }
    var pendingPinY by rememberSaveable { mutableStateOf<Float?>(null) }
    var isAddPinMode by rememberSaveable { mutableStateOf(false) }
    var selectedPinBreakerId by rememberSaveable { mutableStateOf<String?>(null) }

    val activePanel = state.panels.firstOrNull { it.id == state.activePanelId } ?: state.panels.firstOrNull()
    val panelBreakers = remember(state.breakers, activePanel?.id) {
        state.breakers.filter { it.panelId == activePanel?.id }.sortedBy { it.slotNumber }
    }
    val (resolvedPanelForDialog, resolvedEditingBreaker) =
        rememberBreakersDialogTargets(
            activePanel = activePanel,
            panelBreakers = panelBreakers,
            state = state,
            hasOpenDialog = showAddBreaker || editingBreakerId != null,
            editingBreakerId = editingBreakerId,
            onClearMissingBreakerId = { editingBreakerId = null },
        )
    val pendingPinCoords =
        if (pendingPinX != null && pendingPinY != null) pendingPinX!! to pendingPinY!! else null
    val roomsById = remember(state.rooms) { state.rooms.associateBy { it.id } }
    val launchPhotoPicker = rememberPanelPhotoPicker(activePanel, viewModel)
    val panelBitmap = rememberPanelPhotoBitmap(activePanel?.photoPath, activePanel?.updatedAtMs)

    BreakersListScaffold(
        state = state,
        activePanel = activePanel,
        panelBreakers = panelBreakers,
        panelBitmap = panelBitmap,
        roomsById = roomsById.mapValues { it.value.name },
        selectedPinBreakerId = selectedPinBreakerId,
        isAddPinMode = isAddPinMode,
        viewModel = viewModel,
        onNewPanel = { showCreatePanel = true },
        onNewBreaker = {
            pendingPinX = null
            pendingPinY = null
            showAddBreaker = true
        },
        onTogglePinMode = { isAddPinMode = !isAddPinMode },
        onDropPinAt = { x, y ->
            pendingPinX = x
            pendingPinY = y
            isAddPinMode = false
            showAddBreaker = true
        },
        onSelectPin = { id -> selectedPinBreakerId = if (selectedPinBreakerId == id) null else id },
        onEditBreaker = { editingBreakerId = it.id },
        onAttachPhoto = launchPhotoPicker,
        modifier = modifier,
    )

    BreakersEditorDialogs(
        state = state,
        activePanel = activePanel,
        dialogPanel = resolvedPanelForDialog,
        panelBreakers = panelBreakers,
        showCreatePanel = showCreatePanel,
        showAddBreaker = showAddBreaker,
        editingBreaker = resolvedEditingBreaker,
        pendingPinCoords = pendingPinCoords,
        onDismissCreatePanel = { showCreatePanel = false },
        onDismissBreakerDialog = {
            showAddBreaker = false
            editingBreakerId = null
            pendingPinX = null
            pendingPinY = null
        },
        viewModel = viewModel,
    )
}

@Suppress("LongParameterList")
@Composable
private fun BreakersEditorDialogs(
    state: CratePinUiState,
    activePanel: BreakerPanel?,
    dialogPanel: BreakerPanel?,
    panelBreakers: List<CircuitBreaker>,
    showCreatePanel: Boolean,
    showAddBreaker: Boolean,
    editingBreaker: CircuitBreaker?,
    pendingPinCoords: Pair<Float, Float>?,
    onDismissCreatePanel: () -> Unit,
    onDismissBreakerDialog: () -> Unit,
    viewModel: CratePinViewModel,
) {
    if (showCreatePanel) {
        CreatePanelDialog(onDismiss = onDismissCreatePanel, onSave = viewModel::savePanel)
    }

    if ((showAddBreaker || editingBreaker != null) && dialogPanel != null) {
        val nextSlot = (panelBreakers.maxOfOrNull { it.slotNumber } ?: 0) + 1
        BreakerEditorDialog(
            existing = editingBreaker,
            nextSlotSuggestion = nextSlot,
            rooms = state.rooms,
            pinCoords = pendingPinCoords,
            defaultVoltage = state.preferences.defaultBreakerVoltage,
            onDismiss = onDismissBreakerDialog,
            onDelete = editingBreaker?.let { br -> { viewModel.deleteBreaker(br.id) } },
            onSave = { slot, label, amps, volts, poles, type, status, roomId, isCritical, notes ->
                val targetPanel = activePanel ?: return@BreakerEditorDialog
                val pinX = pendingPinCoords?.first ?: editingBreaker?.pinX
                val pinY = pendingPinCoords?.second ?: editingBreaker?.pinY
                viewModel.saveBreaker(
                    existing = editingBreaker,
                    panel = targetPanel,
                    draft = BreakerDraft(slot, label, amps, volts, poles, notes),
                    config = BreakerConfig(type, status, roomId, isCritical, pinX, pinY),
                )
            },
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun BreakersListScaffold(
    state: CratePinUiState,
    activePanel: BreakerPanel?,
    panelBreakers: List<CircuitBreaker>,
    panelBitmap: Bitmap?,
    roomsById: Map<String, String>,
    selectedPinBreakerId: String?,
    isAddPinMode: Boolean,
    viewModel: CratePinViewModel,
    onNewPanel: () -> Unit,
    onNewBreaker: () -> Unit,
    onTogglePinMode: () -> Unit,
    onDropPinAt: (Float, Float) -> Unit,
    onSelectPin: (String) -> Unit,
    onEditBreaker: (CircuitBreaker) -> Unit,
    onAttachPhoto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val trippedBreakers = remember(panelBreakers) { panelBreakers.filter { it.status == BreakerStatus.TRIPPED } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { BreakersHeaderRow(hasPanel = activePanel != null, onNewPanel = onNewPanel, onNewBreaker = onNewBreaker) }
        if (trippedBreakers.isNotEmpty()) {
            item { TrippedAlertStrip(tripped = trippedBreakers, onReset = viewModel::cycleBreakerStatus) }
        }
        if (activePanel == null) {
            item { EmptyPanelCard(onCreatePanel = onNewPanel, onLoadDemo = viewModel::loadDemoBlueprint) }
        } else {
            item {
                PanelSelectorChips(panels = state.panels, activePanel = activePanel, onSelect = viewModel::selectPanel)
            }
            item { BreakerModeRow(activeMode = state.breakerViewMode, onSelectMode = viewModel::setBreakerViewMode) }
            breakerBodyItems(
                mode = state.breakerViewMode,
                panel = activePanel,
                panelBitmap = panelBitmap,
                breakers = panelBreakers,
                roomsById = roomsById,
                selectedBreakerId = selectedPinBreakerId,
                isAddPinMode = isAddPinMode,
                onTogglePinMode = onTogglePinMode,
                onDropPinAt = onDropPinAt,
                onSelectPin = onSelectPin,
                onMovePin = viewModel::updateBreakerPin,
                onAttachPhoto = onAttachPhoto,
                onCycleStatus = viewModel::cycleBreakerStatus,
                onEditBreaker = onEditBreaker,
            )
        }
    }
}

@Suppress("LongParameterList")
private fun LazyListScope.breakerBodyItems(
    mode: BreakerViewMode,
    panel: BreakerPanel,
    panelBitmap: Bitmap?,
    breakers: List<CircuitBreaker>,
    roomsById: Map<String, String>,
    selectedBreakerId: String?,
    isAddPinMode: Boolean,
    onTogglePinMode: () -> Unit,
    onDropPinAt: (Float, Float) -> Unit,
    onSelectPin: (String) -> Unit,
    onMovePin: (String, Float, Float) -> Unit,
    onAttachPhoto: () -> Unit,
    onCycleStatus: (String) -> Unit,
    onEditBreaker: (CircuitBreaker) -> Unit,
) {
    when (mode) {
        BreakerViewMode.PHOTO_MAP -> {
            item {
                BreakerPhotoMapSection(
                    panel = panel,
                    panelBitmap = panelBitmap,
                    breakers = breakers,
                    selectedBreakerId = selectedBreakerId,
                    isAddPinMode = isAddPinMode,
                    roomsById = roomsById,
                    onTogglePinMode = onTogglePinMode,
                    onDropPinAt = onDropPinAt,
                    onSelectPin = onSelectPin,
                    onMovePin = onMovePin,
                    onAttachPhoto = onAttachPhoto,
                    onCycleStatus = onCycleStatus,
                    onEditBreaker = onEditBreaker,
                )
            }
        }
        BreakerViewMode.LOAD_CENTER -> {
            item {
                LoadCenterDiagram(
                    panel = panel,
                    breakers = breakers,
                    onToggleBreaker = onCycleStatus,
                    onInspectBreaker = onEditBreaker,
                )
            }
        }
        BreakerViewMode.LIST -> {
            if (breakers.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.breakers_list_empty, panel.name),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(breakers, key = { it.id }) { br ->
                    BreakerRockerTile(
                        breaker = br,
                        roomName = br.roomId?.let { roomsById[it] }.orEmpty(),
                        onToggleStatus = { onCycleStatus(br.id) },
                        onInspect = { onEditBreaker(br) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PanelSelectorChips(panels: List<BreakerPanel>, activePanel: BreakerPanel, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        panels.forEach { panel ->
            FilterChip(
                selected = panel.id == activePanel.id,
                onClick = { onSelect(panel.id) },
                label = { Text("${panel.name} (${panel.mainAmperage}A)") },
            )
        }
    }
}

@Composable
private fun BreakerModeRow(activeMode: BreakerViewMode, onSelectMode: (BreakerViewMode) -> Unit) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        BreakerViewMode.entries.forEachIndexed { idx, mode ->
            SegmentedButton(
                selected = activeMode == mode,
                onClick = { onSelectMode(mode) },
                shape = SegmentedButtonDefaults.itemShape(idx, BreakerViewMode.entries.size),
                label = { Text(stringResource(mode.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
    }
}

@Composable
private fun BreakersHeaderRow(hasPanel: Boolean, onNewPanel: () -> Unit, onNewBreaker: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.breakers_title), style = MaterialTheme.typography.headlineMedium)
            Text(
                text = stringResource(R.string.breakers_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(onClick = onNewPanel, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.breakers_new_panel_btn), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (hasPanel) {
                Button(onClick = onNewBreaker, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        stringResource(R.string.breakers_new_breaker_btn),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun TrippedAlertStrip(tripped: List<CircuitBreaker>, onReset: (String) -> Unit) {
    val extended = LocalCratePinColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        border = BorderStroke(1.2.dp, extended.breakerCrimson),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f).padding(end = 8.dp),
            ) {
                Icon(
                    Icons.Rounded.Bolt,
                    contentDescription = stringResource(R.string.breakers_cd_tripped_alert),
                    tint = extended.breakerCrimson,
                )
                Column {
                    Text(
                        text = stringResource(R.string.breakers_tripped_count, tripped.size),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                    Text(
                        text = tripped.joinToString(", ") { "#${it.slotNumber} ${it.label}" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
            }
            Button(onClick = { onReset(tripped.first().id) }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.breakers_reset_slot, tripped.first().slotNumber))
            }
        }
    }
}

@Composable
private fun EmptyPanelCard(onCreatePanel: () -> Unit, onLoadDemo: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(
                Icons.Rounded.ElectricalServices,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
            Text(stringResource(R.string.breakers_empty_title), style = MaterialTheme.typography.titleLarge)
            Text(
                text = stringResource(R.string.breakers_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onCreatePanel, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.breakers_empty_create_panel))
            }
            OutlinedButton(onClick = onLoadDemo, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.breakers_empty_load_demo))
            }
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun BreakerPhotoMapSection(
    panel: BreakerPanel,
    panelBitmap: Bitmap?,
    breakers: List<CircuitBreaker>,
    selectedBreakerId: String?,
    isAddPinMode: Boolean,
    roomsById: Map<String, String>,
    onTogglePinMode: () -> Unit,
    onDropPinAt: (Float, Float) -> Unit,
    onSelectPin: (String) -> Unit,
    onMovePin: (String, Float, Float) -> Unit,
    onAttachPhoto: () -> Unit,
    onCycleStatus: (String) -> Unit,
    onEditBreaker: (CircuitBreaker) -> Unit,
) {
    val pins = remember(breakers, selectedBreakerId) { buildBreakerPins(breakers, selectedBreakerId) }
    val inspected = breakers.firstOrNull { it.id == selectedBreakerId }
    var lastInspected by remember { mutableStateOf<CircuitBreaker?>(null) }
    if (inspected != null) {
        lastInspected = inspected
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = panel.name,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            FilterChip(
                selected = isAddPinMode,
                onClick = onTogglePinMode,
                leadingIcon = {
                    Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = {
                    Text(
                        stringResource(
                            if (isAddPinMode) R.string.bin_detail_done_pinning else R.string.breakers_pin_switch,
                        ),
                    )
                },
            )
        }
        InteractivePhotoPinCanvas(
            photoBitmap = panelBitmap,
            pins = pins,
            isAddPinMode = isAddPinMode,
            emptyHintTitle = stringResource(R.string.breakers_pin_empty_hint),
            onAddPinAt = onDropPinAt,
            onSelectPin = onSelectPin,
            onMovePin = onMovePin,
            onAttachPhoto = onAttachPhoto,
        )
        AnimatedVisibility(
            visible = inspected != null,
            enter = fadeIn() + slideInVertically { it / 3 },
            exit = fadeOut(),
        ) {
            lastInspected?.let { br ->
                BreakerPinInspectorCard(
                    breaker = br,
                    roomName = br.roomId?.let { roomsById[it] }.orEmpty(),
                    onCycleStatus = { onCycleStatus(br.id) },
                    onEdit = { onEditBreaker(br) },
                )
            }
        }
    }
}

@Composable
private fun rememberPanelPhotoPicker(activePanel: BreakerPanel?, viewModel: CratePinViewModel): () -> Unit {
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null && activePanel != null) viewModel.attachPanelPhotoFromUri(activePanel, uri)
        }
    return { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
}

@Composable
private fun rememberPanelPhotoBitmap(photoPath: String?, updatedAtMs: Long?): Bitmap? {
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(photoPath, updatedAtMs) {
        bitmap = withContext(Dispatchers.IO) { ImageBitmapUtils.decodeFileBitmap(photoPath) }
    }
    return bitmap
}

@Composable
private fun rememberBreakersDialogTargets(
    activePanel: BreakerPanel?,
    panelBreakers: List<CircuitBreaker>,
    state: CratePinUiState,
    hasOpenDialog: Boolean,
    editingBreakerId: String?,
    onClearMissingBreakerId: () -> Unit,
): Pair<BreakerPanel?, CircuitBreaker?> {
    val dialogPanel =
        activePanel ?: if (!state.isDataLoaded && hasOpenDialog) {
            BreakerPanel(id = state.activePanelId.orEmpty(), name = "", createdAtMs = 0L, updatedAtMs = 0L)
        } else {
            null
        }
    val editingBreaker = remember(panelBreakers, editingBreakerId) {
        editingBreakerId?.let { id -> panelBreakers.firstOrNull { it.id == id } }
    }
    LaunchedEffect(state.isDataLoaded, editingBreakerId, editingBreaker) {
        if (state.isDataLoaded && editingBreakerId != null && editingBreaker == null) {
            onClearMissingBreakerId()
        }
    }
    val resolvedBreaker =
        editingBreaker ?: editingBreakerId?.takeIf { !state.isDataLoaded }?.let { pendingId ->
            CircuitBreaker(
                id = pendingId,
                panelId = dialogPanel?.id.orEmpty(),
                panelName = "",
                slotNumber = 1,
                label = "",
                createdAtMs = 0L,
                updatedAtMs = 0L,
            )
        }
    return dialogPanel to resolvedBreaker
}

private fun buildBreakerPins(breakers: List<CircuitBreaker>, selectedId: String?): List<PinPoint> =
    breakers.mapNotNull { br ->
        val x = br.pinX?.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: return@mapNotNull null
        val y = br.pinY?.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: return@mapNotNull null
        val tone =
            when {
                br.status == BreakerStatus.TRIPPED -> PinTone.CRIMSON
                br.status == BreakerStatus.OFF -> PinTone.AMBER
                br.isCritical -> PinTone.CYAN
                else -> PinTone.EMERALD
            }
        PinPoint(
            id = br.id,
            x = x,
            y = y,
            badgeText = "${br.slotNumber}",
            title = br.label,
            subtitle = "${br.amperage}A · ${br.status.label}",
            tone = tone,
            isSelected = br.id == selectedId,
        )
    }

@Composable
private fun BreakerPinInspectorCard(
    breaker: CircuitBreaker,
    roomName: String,
    onCycleStatus: () -> Unit,
    onEdit: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.breakers_inspector_slot, breaker.slotNumber, breaker.label),
                    style = MaterialTheme.typography.titleSmall,
                )
                TactileSpecChip(text = "${breaker.amperage}A / ${breaker.voltage}V")
            }
            val details = listOf(roomName, breaker.notes).filter { it.isNotBlank() }.joinToString(" · ")
            if (details.isNotBlank()) {
                Text(
                    text = details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val statusLabel = stringResource(breaker.status.labelRes)
                Button(onClick = onCycleStatus, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.breakers_inspector_status, statusLabel))
                }
                OutlinedButton(onClick = onEdit, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.breakers_inspector_edit))
                }
            }
        }
    }
}
