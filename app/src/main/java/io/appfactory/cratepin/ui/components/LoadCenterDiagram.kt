package io.appfactory.cratepin.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.cratepin.R
import io.appfactory.cratepin.domain.model.BreakerPanel
import io.appfactory.cratepin.domain.model.BreakerStatus
import io.appfactory.cratepin.domain.model.CircuitBreaker
import io.appfactory.cratepin.ui.theme.LocalCratePinColors
import io.appfactory.cratepin.ui.theme.MonoCodeStyle

/**
 * Dual-column electrical Load-Center Circuit Schedule Diagram mirroring a physical breaker box door.
 */
@Composable
fun LoadCenterDiagram(
    panel: BreakerPanel,
    breakers: List<CircuitBreaker>,
    onToggleBreaker: (String) -> Unit,
    onInspectBreaker: (CircuitBreaker) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sorted = breakers.sortedBy { it.slotNumber }
    val oddBreakers = sorted.filter { it.slotNumber % 2 == 1 }
    val evenBreakers = sorted.filter { it.slotNumber % 2 == 0 }
    val maxRows = maxOf(oddBreakers.size, evenBreakers.size, 1)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PanelHeaderBus(panel = panel)
            if (sorted.isEmpty()) {
                Text(
                    text = stringResource(R.string.diagram_empty_panel),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            } else {
                for (rowIdx in 0 until maxRows) {
                    val left = oddBreakers.getOrNull(rowIdx)
                    val right = evenBreakers.getOrNull(rowIdx)
                    DiagramBusRow(
                        left = left,
                        right = right,
                        onToggleBreaker = onToggleBreaker,
                        onInspectBreaker = onInspectBreaker,
                    )
                }
            }
        }
    }
}

@Composable
private fun PanelHeaderBus(panel: BreakerPanel) {
    val extended = LocalCratePinColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(text = panel.name.uppercase(), style = MaterialTheme.typography.titleSmall)
                if (panel.locationLabel.isNotBlank()) {
                    Text(
                        text = panel.locationLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Surface(shape = RoundedCornerShape(6.dp), color = extended.labelTapeAmber) {
                Text(
                    text = stringResource(R.string.diagram_main_amps, panel.mainAmperage),
                    style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                    color = extended.onLabelTapeAmber,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun DiagramBusRow(
    left: CircuitBreaker?,
    right: CircuitBreaker?,
    onToggleBreaker: (String) -> Unit,
    onInspectBreaker: (CircuitBreaker) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DiagramCell(
            breaker = left,
            isLeftColumn = true,
            onToggle = { left?.let { onToggleBreaker(it.id) } },
            onInspect = { left?.let { onInspectBreaker(it) } },
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .size(width = 4.dp, height = 46.dp)
                .background(MaterialTheme.colorScheme.outlineVariant),
        )
        DiagramCell(
            breaker = right,
            isLeftColumn = false,
            onToggle = { right?.let { onToggleBreaker(it.id) } },
            onInspect = { right?.let { onInspectBreaker(it) } },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun DiagramCell(
    breaker: CircuitBreaker?,
    isLeftColumn: Boolean,
    onToggle: () -> Unit,
    onInspect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (breaker == null) {
        SpareDiagramCell(modifier = modifier)
        return
    }

    val extended = LocalCratePinColors.current
    val statusColor =
        when (breaker.status) {
            BreakerStatus.ON -> extended.circuitEmerald
            BreakerStatus.OFF -> MaterialTheme.colorScheme.outline
            BreakerStatus.TRIPPED -> extended.breakerCrimson
        }
    val statusContentColor =
        when (breaker.status) {
            BreakerStatus.ON -> extended.onCircuitEmerald
            BreakerStatus.OFF -> Color.White
            BreakerStatus.TRIPPED -> extended.onBreakerCrimson
        }

    Surface(
        modifier = modifier
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onInspect),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.2.dp, statusColor.copy(alpha = 0.75f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (!isLeftColumn) {
                MiniBreakerHandle(breaker, statusColor, statusContentColor, onToggle)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = breaker.label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = "#${breaker.slotNumber} · ${breaker.amperage}A ${breaker.breakerType.shortLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isLeftColumn) {
                MiniBreakerHandle(breaker, statusColor, statusContentColor, onToggle)
            }
        }
    }
}

@Composable
private fun SpareDiagramCell(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.heightIn(min = 54.dp),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.diagram_spare),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MiniBreakerHandle(breaker: CircuitBreaker, color: Color, contentColor: Color, onClick: () -> Unit) {
    val statusLabel = stringResource(breaker.status.labelRes)
    val handleSemantics =
        stringResource(R.string.diagram_cd_mini_handle, breaker.slotNumber, breaker.label, statusLabel)
    Surface(
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .semantics { contentDescription = handleSemantics },
        shape = RoundedCornerShape(6.dp),
        color = color,
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (breaker.status == BreakerStatus.TRIPPED) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp),
                )
            } else {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = contentColor,
                    maxLines = 1,
                )
            }
        }
    }
}
