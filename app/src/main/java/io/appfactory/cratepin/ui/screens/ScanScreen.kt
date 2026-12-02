package io.appfactory.cratepin.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.appfactory.cratepin.domain.model.StorageBin
import io.appfactory.cratepin.domain.vision.NameplateExtraction
import io.appfactory.cratepin.domain.vision.VisionTagSuggestion
import io.appfactory.cratepin.platform.AppTier
import io.appfactory.cratepin.ui.CratePinTab
import io.appfactory.cratepin.ui.CratePinUiState
import io.appfactory.cratepin.ui.CratePinViewModel
import io.appfactory.cratepin.ui.ItemDraft
import io.appfactory.cratepin.ui.ItemHardwareMeta
import io.appfactory.cratepin.ui.ScanStudioMode
import io.appfactory.cratepin.ui.components.CameraScannerView
import io.appfactory.cratepin.ui.components.TactileSpecChip

@Composable
fun ScanScreen(state: CratePinUiState, viewModel: CratePinViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var cameraUnavailable by remember { mutableStateOf(false) }
    var manualInput by rememberSaveable { mutableStateOf("") }
    var selectedTargetBinId by rememberSaveable { mutableStateOf(state.bins.firstOrNull()?.id.orEmpty()) }

    LaunchedEffect(state.bins) {
        if (selectedTargetBinId.isBlank() || state.bins.none { it.id == selectedTargetBinId }) {
            selectedTargetBinId = state.bins.firstOrNull()?.id.orEmpty()
        }
    }
    LaunchedEffect(state.sharedPhotoUri) {
        val uri = state.sharedPhotoUri ?: return@LaunchedEffect
        viewModel.consumeSharedPhotoUri()
        viewModel.analyzeImageFromUri(uri)
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasCameraPermission = it }
    val imagePicker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) viewModel.analyzeImageFromUri(uri)
        }

    ScanMainBody(
        state = state,
        hasCameraPermission = hasCameraPermission,
        cameraUnavailable = cameraUnavailable,
        manualInput = manualInput,
        selectedTargetBinId = selectedTargetBinId,
        onManualChange = { manualInput = it },
        onSelectBin = { selectedTargetBinId = it },
        onRequestCamera = { permissionLauncher.launch(Manifest.permission.CAMERA) },
        onPickPhoto = {
            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onCameraUnavailable = { cameraUnavailable = true },
        viewModel = viewModel,
        modifier = modifier,
    )
}

@Suppress("LongParameterList")
@Composable
private fun ScanMainBody(
    state: CratePinUiState,
    hasCameraPermission: Boolean,
    cameraUnavailable: Boolean,
    manualInput: String,
    selectedTargetBinId: String,
    onManualChange: (String) -> Unit,
    onSelectBin: (String) -> Unit,
    onRequestCamera: () -> Unit,
    onPickPhoto: () -> Unit,
    onCameraUnavailable: () -> Unit,
    viewModel: CratePinViewModel,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScanScreenHeader(appTier = state.appTier) }
        item { ScanModeSelector(activeMode = state.scanMode, onSelectMode = viewModel::setScanMode) }
        if (state.scanMode.isPro && state.appTier != AppTier.PRO) {
            item {
                ProUpgradePreviewCard(
                    title = "${state.scanMode.label} is a CratePin PRO Feature",
                    description = "Snap an open tote or appliance nameplate to extract item tags, brands, " +
                        "model numbers, and serials completely offline on-device.",
                    onUnlockProPreview = { viewModel.setAppTier(AppTier.PRO) },
                    onComparePlans = viewModel::openSubscription,
                )
            }
        } else {
            val isScannerPaused =
                state.scanState.isScanning ||
                    (state.scanMode == ScanStudioMode.QR_SCANNER && state.scanState.detectedQrPayload != null)
            item {
                ScannerViewportCard(
                    hasPermission = hasCameraPermission,
                    cameraUnavailable = cameraUnavailable,
                    torchEnabled = state.scanState.torchEnabled,
                    isPaused = isScannerPaused,
                    showCaptureButton = state.scanMode != ScanStudioMode.QR_SCANNER,
                    onRequestCamera = onRequestCamera,
                    onToggleTorch = viewModel::toggleTorch,
                    onCaptureFrame = viewModel::triggerCameraCapture,
                    onPickPhoto = onPickPhoto,
                    onFrameBitmap = viewModel::processCameraFrame,
                    onCameraUnavailable = onCameraUnavailable,
                )
            }
            if (state.scanState.statusBanner.isNotBlank()) {
                item {
                    ScanStatusBanner(
                        bannerText = state.scanState.statusBanner,
                        engineName = state.scanState.lastEngineName,
                    )
                }
            }
            scanModeBody(
                args =
                ScanBodyArgs(
                    state = state,
                    manualInput = manualInput,
                    onManualChange = onManualChange,
                    selectedBinId = selectedTargetBinId,
                    onSelectBin = onSelectBin,
                    viewModel = viewModel,
                ),
            )
        }
    }
}

private data class ScanBodyArgs(
    val state: CratePinUiState,
    val manualInput: String,
    val onManualChange: (String) -> Unit,
    val selectedBinId: String,
    val onSelectBin: (String) -> Unit,
    val viewModel: CratePinViewModel,
)

private fun LazyListScope.scanModeBody(args: ScanBodyArgs) {
    val state = args.state
    val manualInput = args.manualInput
    val selectedBinId = args.selectedBinId
    val viewModel = args.viewModel
    when (state.scanMode) {
        ScanStudioMode.QR_SCANNER -> {
            item {
                QrStickerScannerControls(
                    state = state,
                    manualInput = manualInput,
                    onManualChange = args.onManualChange,
                    onLookupQr = { viewModel.handleManualOrStickerQr(manualInput) },
                    selectedBindBinId = selectedBinId,
                    onSelectBindBin = args.onSelectBin,
                    onBindSticker = { raw ->
                        if (selectedBinId.isNotBlank()) viewModel.bindCustomQrToBin(selectedBinId, raw)
                    },
                    onOpenMatchedBin = { binId ->
                        viewModel.selectTab(CratePinTab.VAULT)
                        viewModel.openBinDetail(binId)
                    },
                    onClear = viewModel::clearScanResult,
                )
            }
        }
        ScanStudioMode.AI_BIN_TAGGER -> {
            item {
                AiBinVisionResultSection(
                    state = state,
                    manualSample = manualInput,
                    onSampleChange = args.onManualChange,
                    selectedBinId = selectedBinId,
                    onSelectBin = args.onSelectBin,
                    onRunSample = viewModel::runTextAnalysisSample,
                    onAddAllToBin = { suggestions ->
                        if (selectedBinId.isNotBlank()) {
                            viewModel.applyVisionSuggestionsToBin(selectedBinId, suggestions)
                        }
                    },
                )
            }
        }
        ScanStudioMode.NAMEPLATE_OCR -> {
            item {
                ApplianceNameplateOcrSection(
                    state = state,
                    manualSample = manualInput,
                    onSampleChange = args.onManualChange,
                    selectedBinId = selectedBinId,
                    onSelectBin = args.onSelectBin,
                    onRunSample = viewModel::runTextAnalysisSample,
                    onSaveExtractedItem = { ext ->
                        saveExtractedNameplateItem(ext, selectedBinId, viewModel)
                    },
                )
            }
        }
    }
}

private fun saveExtractedNameplateItem(ext: NameplateExtraction, targetBinId: String, viewModel: CratePinViewModel) {
    if (targetBinId.isBlank()) return
    viewModel.saveItem(
        existingItem = null,
        draft =
        ItemDraft(
            binId = targetBinId,
            name = ext.suggestedItemName,
            category = ext.suggestedCategory,
            notes = if (ext.electricalRating.isNotBlank()) "Electrical: ${ext.electricalRating}" else "",
        ),
        meta =
        ItemHardwareMeta(
            brand = ext.brand,
            modelNumber = ext.modelNumber,
            serialNumber = ext.serialNumber,
            tagsCsv = "nameplate-ocr",
        ),
    )
    viewModel.selectTab(CratePinTab.VAULT)
    viewModel.openBinDetail(targetBinId)
}

@Composable
private fun ScanScreenHeader(appTier: AppTier) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("QR & AI Inspection Lab", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "Offline QR stickers, Bin Vision Tagger & Nameplate OCR",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TactileSpecChip(text = appTier.name)
    }
}

@Composable
private fun ScanModeSelector(activeMode: ScanStudioMode, onSelectMode: (ScanStudioMode) -> Unit) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        ScanStudioMode.entries.forEachIndexed { idx, mode ->
            val labelText = if (mode.isPro) "${mode.label} (PRO)" else mode.label
            SegmentedButton(
                selected = activeMode == mode,
                onClick = { onSelectMode(mode) },
                shape = SegmentedButtonDefaults.itemShape(idx, ScanStudioMode.entries.size),
                label = { Text(labelText, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
    }
}

@Composable
private fun ScanStatusBanner(bannerText: String, engineName: String) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(bannerText, style = MaterialTheme.typography.titleSmall)
            if (engineName.isNotBlank()) {
                Text(
                    text = "Engine: $engineName",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ScannerViewportCard(
    hasPermission: Boolean,
    cameraUnavailable: Boolean,
    torchEnabled: Boolean,
    isPaused: Boolean,
    showCaptureButton: Boolean,
    onRequestCamera: () -> Unit,
    onToggleTorch: () -> Unit,
    onCaptureFrame: () -> Unit,
    onPickPhoto: () -> Unit,
    onFrameBitmap: suspend (Bitmap) -> Unit,
    onCameraUnavailable: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (hasPermission && !cameraUnavailable) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(MaterialTheme.shapes.small),
                ) {
                    CameraScannerView(
                        torchEnabled = torchEnabled,
                        isPaused = isPaused,
                        onFrameBitmap = onFrameBitmap,
                        onCameraUnavailable = onCameraUnavailable,
                        modifier = Modifier.fillMaxSize(),
                    )
                    IconButton(
                        onClick = onToggleTorch,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(48.dp),
                    ) {
                        Icon(
                            imageVector = if (torchEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                            contentDescription = "Toggle flashlight",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                if (showCaptureButton) {
                    Button(
                        onClick = onCaptureFrame,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Capture & Analyze Frame")
                    }
                }
            } else {
                CameraFallbackBanner(cameraUnavailable = cameraUnavailable, onRequestCamera = onRequestCamera)
            }
            OutlinedButton(onClick = onPickPhoto, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Inspect Existing Photo from Gallery")
            }
        }
    }
}

@Composable
private fun CameraFallbackBanner(cameraUnavailable: Boolean, onRequestCamera: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            Icons.Rounded.CameraAlt,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(30.dp),
        )
        Text(
            text = if (cameraUnavailable) {
                "No live camera detected on this device"
            } else {
                "Enable Camera for Live QR & OCR Scanning"
            },
            style = MaterialTheme.typography.titleSmall,
        )
        if (!cameraUnavailable) {
            Button(onClick = onRequestCamera, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Grant Camera Access")
            }
        }
    }
}

@Composable
private fun QrStickerScannerControls(
    state: CratePinUiState,
    manualInput: String,
    onManualChange: (String) -> Unit,
    onLookupQr: () -> Unit,
    selectedBindBinId: String,
    onSelectBindBin: (String) -> Unit,
    onBindSticker: (String) -> Unit,
    onOpenMatchedBin: (String) -> Unit,
    onClear: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Scan or Enter DIY Sticker Payload", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = manualInput,
                onValueChange = onManualChange,
                label = { Text("QR / Barcode Value (e.g. DIY-BOX-42)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onLookupQr,
                    enabled = manualInput.isNotBlank(),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Resolve Sticker")
                }
                if (state.scanState.detectedQrPayload != null) {
                    OutlinedButton(onClick = onClear, modifier = Modifier.heightIn(min = 48.dp)) { Text("Reset") }
                }
            }
            val matchedBinId = state.scanState.matchedBinId
            val scannedRaw = state.scanState.detectedQrPayload
            if (matchedBinId != null) {
                Button(
                    onClick = { onOpenMatchedBin(matchedBinId) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text("Open Matched Bin")
                }
            } else if (scannedRaw != null) {
                if (state.bins.isEmpty()) {
                    EmptyBinsHintCaption()
                } else {
                    Text("Bind '$scannedRaw' to Bin:", style = MaterialTheme.typography.labelLarge)
                    BinTargetChips(bins = state.bins, selectedId = selectedBindBinId, onSelect = onSelectBindBin)
                    Button(
                        onClick = { onBindSticker(scannedRaw) },
                        enabled = selectedBindBinId.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text("Bind DIY Sticker to Selected Bin") }
                }
            }
        }
    }
}

@Composable
private fun AiBinVisionResultSection(
    state: CratePinUiState,
    manualSample: String,
    onSampleChange: (String) -> Unit,
    selectedBinId: String,
    onSelectBin: (String) -> Unit,
    onRunSample: (String) -> Unit,
    onAddAllToBin: (List<VisionTagSuggestion>) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("On-Device Bin Vision & Label Tagger", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = manualSample,
                onValueChange = onSampleChange,
                label = { Text("Paste tote label text or pick a photo above") },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val sample = "DEWALT 20V DRILL SOCKET WRENCH HDMI CABLE ADAPTER"
                        onSampleChange(sample)
                        onRunSample(sample)
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Test Demo Tote") }
                Button(
                    onClick = { onRunSample(manualSample) },
                    enabled = manualSample.isNotBlank(),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) { Text("Analyze Tags") }
            }
            state.scanState.binVisionAnalysis?.let { analysis ->
                VisionAnalysisChipsAndSave(
                    tags = analysis.tags,
                    suggestions = analysis.suggestions,
                    bins = state.bins,
                    selectedBinId = selectedBinId,
                    onSelectBin = onSelectBin,
                    onAddAllToBin = onAddAllToBin,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VisionAnalysisChipsAndSave(
    tags: List<String>,
    suggestions: List<VisionTagSuggestion>,
    bins: List<StorageBin>,
    selectedBinId: String,
    onSelectBin: (String) -> Unit,
    onAddAllToBin: (List<VisionTagSuggestion>) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        tags.forEach { tag -> TactileSpecChip(text = "#$tag") }
    }
    suggestions.forEach { sug ->
        Text(
            text = "• ${sug.label} (${sug.category}) · ${(sug.confidence * 100).toInt()}% conf",
            style = MaterialTheme.typography.bodySmall,
        )
    }
    if (bins.isEmpty()) {
        EmptyBinsHintCaption()
    } else {
        BinTargetChips(bins = bins, selectedId = selectedBinId, onSelect = onSelectBin)
        Button(
            onClick = { onAddAllToBin(suggestions) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text("Add ${suggestions.size} Suggested Item(s) to Bin")
        }
    }
}

@Composable
private fun ApplianceNameplateOcrSection(
    state: CratePinUiState,
    manualSample: String,
    onSampleChange: (String) -> Unit,
    selectedBinId: String,
    onSelectBin: (String) -> Unit,
    onRunSample: (String) -> Unit,
    onSaveExtractedItem: (NameplateExtraction) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Appliance Serial & Model OCR", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = manualSample,
                onValueChange = onSampleChange,
                label = { Text("OCR / Nameplate Text") },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val sample = "WHIRLPOOL MOD: WFW5620HW0 S/N: C240981234 120V 12A 60Hz"
                        onSampleChange(sample)
                        onRunSample(sample)
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Test Nameplate") }
                Button(
                    onClick = { onRunSample(manualSample) },
                    enabled = manualSample.isNotBlank(),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) { Text("Extract Fields") }
            }
            state.scanState.nameplateExtraction?.takeIf { it.confidence > 0f }?.let { ext ->
                ExtractedNameplatePreviewBox(ext = ext)
                if (state.bins.isEmpty()) {
                    EmptyBinsHintCaption()
                } else {
                    BinTargetChips(bins = state.bins, selectedId = selectedBinId, onSelect = onSelectBin)
                    Button(
                        onClick = { onSaveExtractedItem(ext) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text("Save Extracted Appliance to Bin") }
                }
            }
        }
    }
}

@Composable
private fun EmptyBinsHintCaption() {
    Text(
        text = "Create a bin in Vault first to attach stickers or items.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ExtractedNameplatePreviewBox(ext: NameplateExtraction) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Brand: ${ext.brand.ifBlank { "—" }}", style = MaterialTheme.typography.bodyMedium)
            Text("Model: ${ext.modelNumber.ifBlank { "—" }}", style = MaterialTheme.typography.labelLarge)
            Text("Serial: ${ext.serialNumber.ifBlank { "—" }}", style = MaterialTheme.typography.labelLarge)
            if (ext.electricalRating.isNotBlank()) {
                Text("Rating: ${ext.electricalRating}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BinTargetChips(bins: List<StorageBin>, selectedId: String, onSelect: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        bins.take(6).forEach { bin ->
            FilterChip(
                selected = selectedId == bin.id,
                onClick = { onSelect(bin.id) },
                label = { Text("${bin.codeTag} · ${bin.label}") },
            )
        }
    }
}

@Composable
fun ProUpgradePreviewCard(
    title: String,
    description: String,
    onUnlockProPreview: () -> Unit,
    modifier: Modifier = Modifier,
    onComparePlans: (() -> Unit)? = null,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            Text(description, style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onUnlockProPreview, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("Unlock CratePin Pro", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (onComparePlans != null) {
                OutlinedButton(onClick = onComparePlans, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Compare Free vs Pro", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
