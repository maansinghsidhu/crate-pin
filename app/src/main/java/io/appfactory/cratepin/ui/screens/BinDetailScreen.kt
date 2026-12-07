package io.appfactory.cratepin.ui.screens

import android.content.Context
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.appfactory.cratepin.R
import io.appfactory.cratepin.domain.model.InventoryItem
import io.appfactory.cratepin.domain.model.PinPoint
import io.appfactory.cratepin.domain.model.PinTone
import io.appfactory.cratepin.domain.model.RoomZone
import io.appfactory.cratepin.domain.model.StorageBin
import io.appfactory.cratepin.domain.model.ValueFormatter
import io.appfactory.cratepin.platform.CratePinShareHelper
import io.appfactory.cratepin.platform.ImageBitmapUtils
import io.appfactory.cratepin.ui.BinDraft
import io.appfactory.cratepin.ui.BinFlags
import io.appfactory.cratepin.ui.CratePinViewModel
import io.appfactory.cratepin.ui.ItemDraft
import io.appfactory.cratepin.ui.ItemHardwareMeta
import io.appfactory.cratepin.ui.components.EmbossedLabelTapeBadge
import io.appfactory.cratepin.ui.components.InteractivePhotoPinCanvas
import io.appfactory.cratepin.ui.components.QrStickerPreviewCard
import io.appfactory.cratepin.ui.components.TactileSpecChip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun BinDetailScreen(
    bin: StorageBin,
    room: RoomZone?,
    rooms: List<RoomZone>,
    items: List<InventoryItem>,
    viewModel: CratePinViewModel,
    onBack: () -> Unit,
    isDataLoaded: Boolean = true,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var isAddPinMode by rememberSaveable { mutableStateOf(false) }
    var selectedItemId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingPinCoords by rememberSaveable { mutableStateOf<Pair<Float, Float>?>(null) }
    var editingItemId by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddItem by rememberSaveable { mutableStateOf(false) }
    var showEditBin by rememberSaveable { mutableStateOf(false) }
    var showCustomQrDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteBinConfirm by rememberSaveable { mutableStateOf(false) }

    val launchPhotoPicker = rememberBinPhotoPicker(bin, viewModel)
    val photoBitmap = rememberBinPhotoBitmap(bin.photoPath, bin.updatedAtMs)
    val pins = remember(items, selectedItemId, bin.isFragile) { buildBinPins(items, selectedItemId, bin.isFragile) }
    val inspectedItem = items.firstOrNull { it.id == selectedItemId }
    val resolvedEditingItem =
        rememberResolvedEditingItem(bin.id, items, isDataLoaded, editingItemId) { editingItemId = null }

    BinDetailFeed(
        bin = bin,
        room = room,
        items = items,
        photoBitmap = photoBitmap,
        pins = pins,
        isAddPinMode = isAddPinMode,
        inspectedItem = inspectedItem,
        onBack = onBack,
        onShowEditBin = { showEditBin = true },
        onShowDeleteBin = { showDeleteBinConfirm = true },
        onTogglePinMode = { isAddPinMode = !isAddPinMode },
        onAddPinAt = { x, y ->
            pendingPinCoords = x to y
            isAddPinMode = false
            showAddItem = true
        },
        onSelectPin = { id -> selectedItemId = if (selectedItemId == id) null else id },
        onAttachPhoto = launchPhotoPicker,
        onAddItem = {
            pendingPinCoords = null
            showAddItem = true
        },
        onEditItem = { editingItemId = it.id },
        onClearSelection = { selectedItemId = null },
        onShareSticker = { shareBinSticker(context, bin, viewModel) },
        onBindCustomQr = { showCustomQrDialog = true },
        viewModel = viewModel,
    )

    BinDetailModalDialogs(
        bin = bin,
        rooms = rooms,
        itemCount = items.size,
        showAddItem = showAddItem,
        editingItem = resolvedEditingItem,
        pendingPinCoords = pendingPinCoords,
        showEditBin = showEditBin,
        showCustomQrDialog = showCustomQrDialog,
        showDeleteBinConfirm = showDeleteBinConfirm,
        onCloseItemDialog = {
            showAddItem = false
            editingItemId = null
            pendingPinCoords = null
        },
        onCloseEditBin = { showEditBin = false },
        onCloseCustomQr = { showCustomQrDialog = false },
        onCloseDeleteConfirm = { showDeleteBinConfirm = false },
        viewModel = viewModel,
    )
}

@Composable
private fun rememberBinPhotoPicker(bin: StorageBin, viewModel: CratePinViewModel): () -> Unit {
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) viewModel.attachBinPhotoFromUri(bin, uri)
        }
    return { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
}

@Composable
private fun rememberResolvedEditingItem(
    binId: String,
    items: List<InventoryItem>,
    isDataLoaded: Boolean,
    editingItemId: String?,
    onClearMissingItemId: () -> Unit,
): InventoryItem? {
    val editingItem = remember(items, editingItemId) {
        editingItemId?.let { id -> items.firstOrNull { it.id == id } }
    }
    LaunchedEffect(isDataLoaded, editingItemId, editingItem) {
        if (isDataLoaded && editingItemId != null && editingItem == null) {
            onClearMissingItemId()
        }
    }
    return editingItem ?: editingItemId?.takeIf { !isDataLoaded }?.let { pendingId ->
        InventoryItem(
            id = pendingId,
            binId = binId,
            name = "",
            createdAtMs = 0L,
            updatedAtMs = 0L,
        )
    }
}

private fun shareBinSticker(context: Context, bin: StorageBin, viewModel: CratePinViewModel) {
    val chooserTitle = context.getString(R.string.bin_detail_share_sticker_chooser)
    viewModel.shareBinQrSticker(bin) { file ->
        CratePinShareHelper.shareFile(context, file, "image/png", chooserTitle)
    }
}

@Composable
private fun rememberBinPhotoBitmap(path: String?, updatedAtMs: Long): Bitmap? {
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(path, updatedAtMs) {
        bitmap = withContext(Dispatchers.IO) { ImageBitmapUtils.decodeFileBitmap(path) }
    }
    return bitmap
}

@Suppress("LongParameterList")
@Composable
private fun BinDetailFeed(
    bin: StorageBin,
    room: RoomZone?,
    items: List<InventoryItem>,
    photoBitmap: Bitmap?,
    pins: List<PinPoint>,
    isAddPinMode: Boolean,
    inspectedItem: InventoryItem?,
    onBack: () -> Unit,
    onShowEditBin: () -> Unit,
    onShowDeleteBin: () -> Unit,
    onTogglePinMode: () -> Unit,
    onAddPinAt: (Float, Float) -> Unit,
    onSelectPin: (String) -> Unit,
    onAttachPhoto: () -> Unit,
    onAddItem: () -> Unit,
    onEditItem: (InventoryItem) -> Unit,
    onClearSelection: () -> Unit,
    onShareSticker: () -> Unit,
    onBindCustomQr: () -> Unit,
    viewModel: CratePinViewModel,
) {
    var lastInspectedItem by remember { mutableStateOf<InventoryItem?>(null) }
    if (inspectedItem != null) {
        lastInspectedItem = inspectedItem
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { BinDetailTopBar(bin = bin, onBack = onBack, onEdit = onShowEditBin, onDelete = onShowDeleteBin) }
        item { PinCanvasHeaderRow(isAddPinMode = isAddPinMode, onToggle = onTogglePinMode) }
        item {
            BinPinCanvasSection(
                binLabel = bin.label,
                photoBitmap = photoBitmap,
                pins = pins,
                isAddPinMode = isAddPinMode,
                inspectedItem = inspectedItem,
                lastInspectedItem = lastInspectedItem,
                onAddPinAt = onAddPinAt,
                onSelectPin = onSelectPin,
                onMovePin = viewModel::updateItemPin,
                onAttachPhoto = onAttachPhoto,
                onEditItem = onEditItem,
                onUnpinItem = { itemId ->
                    viewModel.updateItemPin(itemId, null, null)
                    onClearSelection()
                },
                onDeleteItem = { itemId ->
                    viewModel.deleteItem(itemId)
                    onClearSelection()
                },
            )
        }
        item { StoredItemsHeader(count = items.size, onAddItem = onAddItem) }
        if (items.isEmpty()) {
            item { EmptyBinItemsCard() }
        } else {
            items(items, key = { it.id }) { item ->
                BinItemRow(
                    item = item,
                    onClick = { onEditItem(item) },
                    onPinSelect = { if (item.hasPin) onSelectPin(item.id) else onEditItem(item) },
                )
            }
        }
        item {
            QrStickerPreviewCard(
                bin = bin,
                roomName = room?.name.orEmpty(),
                items = items,
                onSharePngSticker = onShareSticker,
                onBindCustomQr = onBindCustomQr,
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun BinPinCanvasSection(
    binLabel: String,
    photoBitmap: Bitmap?,
    pins: List<PinPoint>,
    isAddPinMode: Boolean,
    inspectedItem: InventoryItem?,
    lastInspectedItem: InventoryItem?,
    onAddPinAt: (Float, Float) -> Unit,
    onSelectPin: (String) -> Unit,
    onMovePin: (String, Float, Float) -> Unit,
    onAttachPhoto: () -> Unit,
    onEditItem: (InventoryItem) -> Unit,
    onUnpinItem: (String) -> Unit,
    onDeleteItem: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        InteractivePhotoPinCanvas(
            photoBitmap = photoBitmap,
            pins = pins,
            isAddPinMode = isAddPinMode,
            emptyHintTitle = stringResource(R.string.bin_detail_pin_empty_hint, binLabel),
            onAddPinAt = onAddPinAt,
            onSelectPin = onSelectPin,
            onMovePin = onMovePin,
            onAttachPhoto = onAttachPhoto,
        )
        AnimatedVisibility(
            visible = inspectedItem != null,
            enter = fadeIn() + slideInVertically { it / 3 },
            exit = fadeOut(),
        ) {
            lastInspectedItem?.let { item ->
                PinInspectorCard(
                    item = item,
                    onEdit = { onEditItem(item) },
                    onUnpin = { onUnpinItem(item.id) },
                    onDelete = { onDeleteItem(item.id) },
                )
            }
        }
    }
}

private fun buildBinPins(items: List<InventoryItem>, selectedItemId: String?, isFragile: Boolean): List<PinPoint> =
    items.mapIndexedNotNull { idx, item ->
        val x = item.pinX?.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: return@mapIndexedNotNull null
        val y = item.pinY?.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: return@mapIndexedNotNull null
        PinPoint(
            id = item.id,
            x = x,
            y = y,
            badgeText = item.pinLabel.ifBlank { "${idx + 1}" },
            title = item.name,
            subtitle = ValueFormatter.formatCurrencyCents(item.totalValueCents),
            tone = if (isFragile) PinTone.AMBER else PinTone.CYAN,
            isSelected = item.id == selectedItemId,
        )
    }

@Composable
private fun BinDetailTopBar(bin: StorageBin, onBack: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f),
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.bin_detail_cd_back),
                )
            }
            Column {
                EmbossedLabelTapeBadge(codeText = bin.codeTag)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = bin.label, style = MaterialTheme.typography.titleLarge)
            }
        }
        Row {
            IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.bin_detail_cd_edit))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.bin_detail_cd_delete))
            }
        }
    }
}

@Composable
private fun PinCanvasHeaderRow(isAddPinMode: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.bin_detail_pin_header),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        FilterChip(
            selected = isAddPinMode,
            onClick = onToggle,
            leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(16.dp)) },
            label = {
                Text(
                    stringResource(
                        if (isAddPinMode) R.string.bin_detail_done_pinning else R.string.bin_detail_drop_pin,
                    ),
                )
            },
        )
    }
}

@Composable
private fun StoredItemsHeader(count: Int, onAddItem: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.bin_detail_stored_items_header, count),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        Button(onClick = onAddItem, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.bin_detail_add_item))
        }
    }
}

@Composable
private fun EmptyBinItemsCard() {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(R.string.bin_detail_empty_items),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun BinDetailModalDialogs(
    bin: StorageBin,
    rooms: List<RoomZone>,
    itemCount: Int,
    showAddItem: Boolean,
    editingItem: InventoryItem?,
    pendingPinCoords: Pair<Float, Float>?,
    showEditBin: Boolean,
    showCustomQrDialog: Boolean,
    showDeleteBinConfirm: Boolean,
    onCloseItemDialog: () -> Unit,
    onCloseEditBin: () -> Unit,
    onCloseCustomQr: () -> Unit,
    onCloseDeleteConfirm: () -> Unit,
    viewModel: CratePinViewModel,
) {
    if (showAddItem || editingItem != null) {
        ItemEditorDialog(
            existingItem = editingItem,
            pinCoords = pendingPinCoords,
            onDismiss = onCloseItemDialog,
            onSave = { name, cat, qty, cents, brand, model, serial, tags, notes ->
                viewModel.saveItem(
                    existingItem = editingItem,
                    draft = ItemDraft(bin.id, name, cat, qty, cents, notes),
                    meta =
                    ItemHardwareMeta(
                        brand = brand,
                        modelNumber = model,
                        serialNumber = serial,
                        tagsCsv = tags,
                        pinX = pendingPinCoords?.first ?: editingItem?.pinX,
                        pinY = pendingPinCoords?.second ?: editingItem?.pinY,
                    ),
                )
            },
        )
    }
    if (showEditBin) {
        BinEditorDialog(
            existingBin = bin,
            rooms = rooms,
            initialRoomId = bin.roomId,
            onDismiss = onCloseEditBin,
            onSave = { roomId, label, tag, shelf, cat, fragile, seasonal, pinned, notes ->
                viewModel.saveBin(
                    existingBin = bin,
                    draft = BinDraft(roomId, label, tag, shelf, cat, notes),
                    flags = BinFlags(fragile, seasonal, pinned),
                )
            },
        )
    }
    if (showCustomQrDialog) {
        BindCustomQrDialog(
            initialPayload = bin.qrPayload,
            onDismiss = onCloseCustomQr,
            onSave = { rawQr ->
                viewModel.bindCustomQrToBin(bin.id, rawQr)
                onCloseCustomQr()
            },
        )
    }
    if (showDeleteBinConfirm) {
        AlertDialog(
            onDismissRequest = onCloseDeleteConfirm,
            title = { Text(stringResource(R.string.bin_detail_delete_title, bin.label)) },
            text = { Text(stringResource(R.string.bin_detail_delete_message, itemCount)) },
            confirmButton = {
                Button(onClick = {
                    onCloseDeleteConfirm()
                    viewModel.deleteBin(bin.id)
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = onCloseDeleteConfirm) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun BindCustomQrDialog(initialPayload: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var customQrText by rememberSaveable(initialPayload) { mutableStateOf(initialPayload) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.bin_detail_bind_qr_title)) },
        text = {
            OutlinedTextField(
                value = customQrText,
                onValueChange = { customQrText = it },
                label = { Text(stringResource(R.string.bin_detail_qr_payload_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(onClick = { onSave(customQrText) }, enabled = customQrText.isNotBlank()) {
                Text(stringResource(R.string.bin_detail_save_qr_tag))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PinInspectorCard(item: InventoryItem, onEdit: () -> Unit, onUnpin: () -> Unit, onDelete: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.bin_detail_pin_inspector_title, item.pinLabel, item.name),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                TactileSpecChip(text = ValueFormatter.formatCurrencyCents(item.totalValueCents))
            }
            val details =
                listOfNotNull(
                    stringResource(R.string.bin_detail_pin_qty, item.quantity),
                    item.brand.takeIf { it.isNotBlank() },
                    item.modelNumber.takeIf { it.isNotBlank() }?.let {
                        stringResource(R.string.bin_detail_pin_model, it)
                    },
                    item.serialNumber.takeIf { it.isNotBlank() }?.let {
                        stringResource(R.string.bin_detail_pin_serial, it)
                    },
                ).joinToString(" · ")
            Text(details, style = MaterialTheme.typography.bodySmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                OutlinedButton(onClick = onEdit, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_edit))
                }
                OutlinedButton(onClick = onUnpin, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_unpin))
                }
                TextButton(onClick = onDelete, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_delete))
                }
            }
        }
    }
}

@Composable
private fun BinItemRow(item: InventoryItem, onClick: () -> Unit, onPinSelect: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(text = item.name, style = MaterialTheme.typography.titleSmall)
                val meta =
                    listOfNotNull(
                        stringResource(R.string.bin_detail_qty_multiplier, item.quantity),
                        item.category,
                        item.brand.takeIf { it.isNotBlank() },
                        item.modelNumber.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (item.hasPin) {
                    IconButton(onClick = onPinSelect, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Rounded.PushPin,
                            contentDescription = stringResource(R.string.bin_detail_cd_inspect_pin, item.pinLabel),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                TactileSpecChip(text = ValueFormatter.formatCurrencyCents(item.totalValueCents))
            }
        }
    }
}
