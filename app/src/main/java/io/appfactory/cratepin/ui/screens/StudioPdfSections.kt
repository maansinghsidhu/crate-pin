package io.appfactory.cratepin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.cratepin.domain.export.InsuranceReportCalculator
import io.appfactory.cratepin.domain.export.LabelSheetPaginator
import io.appfactory.cratepin.domain.export.LabelSheetTemplate
import io.appfactory.cratepin.domain.model.StorageBin
import io.appfactory.cratepin.domain.model.ValueFormatter
import io.appfactory.cratepin.platform.AppTier
import io.appfactory.cratepin.platform.CratePinShareHelper
import io.appfactory.cratepin.ui.CratePinUiState
import io.appfactory.cratepin.ui.CratePinViewModel
import io.appfactory.cratepin.ui.components.TactileSpecChip
import io.appfactory.cratepin.ui.theme.LocalCratePinColors
import io.appfactory.cratepin.ui.theme.MonoCodeStyle

@Composable
fun LabelSheetDesignerCard(state: CratePinUiState, viewModel: CratePinViewModel) {
    val context = LocalContext.current
    val selectedBins =
        if (state.studioState.selectedLabelBinIds.isEmpty()) {
            state.bins
        } else {
            state.bins.filter { it.id in state.studioState.selectedLabelBinIds }
        }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.GridView, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Multi-Up QR Label Sheet PDF", style = MaterialTheme.typography.titleMedium)
                }
                TactileSpecChip(text = "PRO")
            }

            if (state.appTier != AppTier.PRO) {
                ProUpgradePreviewCard(
                    title = "Printable Multi-Up Avery & Thermal QR Sheets",
                    description = "Export 30-up, 10-up, 6-up Avery or 4×6 thermal sticker PDFs with bin contents & " +
                        "slot offset so partial sticker sheets are never wasted.",
                    onUnlockProPreview = { viewModel.setAppTier(AppTier.PRO) },
                    onComparePlans = viewModel::openSubscription,
                )
            } else {
                LabelSheetDesignerControls(
                    state = state,
                    selectedBins = selectedBins,
                    viewModel = viewModel,
                    onExportPdf = {
                        viewModel.generateLabelSheetPdf { pdfFile ->
                            CratePinShareHelper.shareFile(
                                context,
                                pdfFile,
                                "application/pdf",
                                "Print or Share QR Sheet PDF",
                            )
                        }
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LabelSheetDesignerControls(
    state: CratePinUiState,
    selectedBins: List<StorageBin>,
    viewModel: CratePinViewModel,
    onExportPdf: () -> Unit,
) {
    val template = state.studioState.selectedTemplate
    Text(
        text = template.subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        LabelSheetTemplate.entries.forEach { t ->
            FilterChip(
                selected = template == t,
                onClick = { viewModel.updateLabelSheetTemplate(t) },
                label = { Text(t.displayName) },
            )
        }
    }
    LabelSheetGridPreview(
        template = template,
        labelCount = selectedBins.size,
        startOffset = state.studioState.startSlotOffset,
    )
    SlotOffsetStepperRow(
        startOffset = state.studioState.startSlotOffset,
        onDecrease = { viewModel.updateStartSlotOffset(state.studioState.startSlotOffset - 1) },
        onIncrease = { viewModel.updateStartSlotOffset(state.studioState.startSlotOffset + 1) },
    )
    if (state.bins.isNotEmpty()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            state.bins.take(8).forEach { bin ->
                FilterChip(
                    selected = bin.id in state.studioState.selectedLabelBinIds,
                    onClick = { viewModel.toggleLabelBinSelection(bin.id) },
                    label = { Text(bin.codeTag) },
                )
            }
        }
    }
    val pages = LabelSheetPaginator.pageCount(template, selectedBins.size, state.studioState.startSlotOffset)
    val pageUnit = if (pages == 1) "page" else "pages"
    Button(
        onClick = onExportPdf,
        enabled = !state.studioState.isBusy && selectedBins.isNotEmpty(),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Text(
            text = "Export QR Sheet PDF (${selectedBins.size} labels · $pages $pageUnit)",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SlotOffsetStepperRow(startOffset: Int, onDecrease: () -> Unit, onIncrease: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = "Skip Used Slots: $startOffset", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onDecrease, modifier = Modifier.heightIn(min = 48.dp)) { Text("-1") }
            OutlinedButton(onClick = onIncrease, modifier = Modifier.heightIn(min = 48.dp)) { Text("+1") }
        }
    }
}

@Composable
private fun LabelSheetGridPreview(template: LabelSheetTemplate, labelCount: Int, startOffset: Int) {
    val extended = LocalCratePinColors.current
    val borderCol = MaterialTheme.colorScheme.outlineVariant
    val activeFill = extended.blueprintCyan.copy(alpha = 0.25f)
    val activeStroke = extended.blueprintCyan
    val skipFill = extended.labelTapeAmber.copy(alpha = 0.22f)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp),
    ) {
        val cols = template.columns
        val rows = template.rows
        val pad = 8.dp.toPx()
        val gap = 4.dp.toPx()
        val sheetW = size.width - pad * 2f
        val sheetH = size.height - pad * 2f
        drawRoundRect(
            color = borderCol,
            topLeft = Offset(pad, pad),
            size = Size(sheetW, sheetH),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            style = Stroke(width = 1.4f),
        )
        val cellW = (sheetW - gap * (cols + 1)) / cols
        val cellH = (sheetH - gap * (rows + 1)) / rows
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val idx = r * cols + c
                val left = pad + gap + c * (cellW + gap)
                val top = pad + gap + r * (cellH + gap)
                val isSkipped = idx < startOffset
                val isActive = idx >= startOffset && idx < startOffset + labelCount
                val fill = when {
                    isSkipped -> skipFill
                    isActive -> activeFill
                    else -> borderCol.copy(alpha = 0.15f)
                }
                drawRoundRect(
                    color = fill,
                    topLeft = Offset(left, top),
                    size = Size(cellW, cellH),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                )
                if (isActive) {
                    drawRoundRect(
                        color = activeStroke,
                        topLeft = Offset(left, top),
                        size = Size(cellW, cellH),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                        style = Stroke(width = 1.2f),
                    )
                }
            }
        }
    }
}

@Composable
fun InsuranceManifestCard(state: CratePinUiState, viewModel: CratePinViewModel) {
    val context = LocalContext.current
    val summary = remember(state.rooms, state.bins, state.items) {
        InsuranceReportCalculator.summarize(state.rooms, state.bins, state.items)
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Moving & Insurance PDF Packet", style = MaterialTheme.typography.titleMedium)
                }
                TactileSpecChip(text = "PRO")
            }
            if (state.appTier != AppTier.PRO) {
                ProUpgradePreviewCard(
                    title = "Home Insurance Replacement-Value Packet",
                    description = "Export an insurance-grade PDF dossier with category valuation charts, room " +
                        "totals, serial numbers, photo index, and electrical breaker schedule.",
                    onUnlockProPreview = { viewModel.setAppTier(AppTier.PRO) },
                    onComparePlans = viewModel::openSubscription,
                )
            } else {
                InsuranceManifestControls(
                    state = state,
                    summary = summary,
                    viewModel = viewModel,
                    onGenerate = {
                        viewModel.generateInsurancePacketPdf { pdfFile ->
                            CratePinShareHelper.shareFile(
                                context,
                                pdfFile,
                                "application/pdf",
                                "Share Insurance / Moving PDF",
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun InsuranceManifestControls(
    state: CratePinUiState,
    summary: io.appfactory.cratepin.domain.export.InsuranceValuationSummary,
    viewModel: CratePinViewModel,
    onGenerate: () -> Unit,
) {
    val formattedTotal = ValueFormatter.formatCurrencyCents(summary.totalReplacementValueCents)
    Text(
        text = "Insured Total: $formattedTotal · ${summary.totalBins} bins · ${summary.totalItems} items",
        style = MonoCodeStyle,
        color = MaterialTheme.colorScheme.primary,
    )
    OutlinedTextField(
        value = state.studioState.packetTitle,
        onValueChange = { viewModel.updatePacketConfig(title = it) },
        label = { Text("Packet Header Title") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    StudioCheckRow(
        label = "Include photographic evidence index",
        checked = state.studioState.includePhotoIndexInPacket,
        onCheckedChange = { viewModel.updatePacketConfig(includePhotos = it) },
    )
    StudioCheckRow(
        label = "Include electrical circuit breaker directory",
        checked = state.studioState.includeBreakersInPacket,
        onCheckedChange = { viewModel.updatePacketConfig(includeBreakers = it) },
    )
    Button(
        onClick = onGenerate,
        enabled = !state.studioState.isBusy,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Generate & Share PDF Packet")
    }
}

@Composable
private fun StudioCheckRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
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
        Text(text = label, style = MaterialTheme.typography.bodySmall)
    }
}
