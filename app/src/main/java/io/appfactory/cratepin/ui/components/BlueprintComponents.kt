package io.appfactory.cratepin.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.cratepin.R
import io.appfactory.cratepin.domain.model.BreakerStatus
import io.appfactory.cratepin.domain.model.CircuitBreaker
import io.appfactory.cratepin.ui.theme.LocalCratePinColors
import io.appfactory.cratepin.ui.theme.MonoCodeStyle

/**
 * Architectural cyanotype drafting cross-grid backdrop drawn cleanly via Compose Canvas.
 */
@Composable
fun DraftingGridBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val gridColor = LocalCratePinColors.current.gridHairline
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawBlueprintGridLines(gridColor)
        }
        content()
    }
}

private fun DrawScope.drawBlueprintGridLines(lineColor: Color) {
    val minorStep = 24.dp.toPx()
    val minorColor = lineColor.copy(alpha = 0.55f)
    val majorColor = lineColor.copy(alpha = 0.95f)

    var x = 0f
    var col = 0
    while (x <= size.width) {
        val isMajor = col % 4 == 0
        drawLine(
            color = if (isMajor) majorColor else minorColor,
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = if (isMajor) 1.2f else 0.6f,
        )
        x += minorStep
        col++
    }
    var y = 0f
    var row = 0
    while (y <= size.height) {
        val isMajor = row % 4 == 0
        drawLine(
            color = if (isMajor) majorColor else minorColor,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = if (isMajor) 1.2f else 0.6f,
        )
        y += minorStep
        row++
    }
}

/**
 * Signature notched embossed label-maker tape badge (`Label-Tape Amber #EAB308`).
 */
@Composable
fun EmbossedLabelTapeBadge(
    codeText: String,
    modifier: Modifier = Modifier,
    backgroundColor: Color = LocalCratePinColors.current.labelTapeAmber,
    textColor: Color = LocalCratePinColors.current.onLabelTapeAmber,
) {
    val notchedTapeShape =
        GenericShape { size, _ ->
            val notch = size.height * 0.22f
            moveTo(notch, 0f)
            lineTo(size.width - notch, 0f)
            lineTo(size.width, notch)
            lineTo(size.width, size.height - notch)
            lineTo(size.width - notch, size.height)
            lineTo(notch, size.height)
            lineTo(0f, size.height - notch)
            lineTo(0f, notch)
            close()
        }
    Surface(
        modifier = modifier,
        shape = notchedTapeShape,
        color = backgroundColor,
        shadowElevation = 1.dp,
    ) {
        Text(
            text = codeText.uppercase(),
            style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun TactileSpecChip(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = containerColor,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

/**
 * Tactile circuit breaker rocker switch card with animated throw position and haptic snap.
 */
@Composable
fun BreakerRockerTile(
    breaker: CircuitBreaker,
    roomName: String,
    onToggleStatus: () -> Unit,
    onInspect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = LocalCratePinColors.current
    val statusColor by animateColorAsState(
        targetValue =
        when (breaker.status) {
            BreakerStatus.ON -> extended.circuitEmerald
            BreakerStatus.OFF -> MaterialTheme.colorScheme.outline
            BreakerStatus.TRIPPED -> extended.breakerCrimson
        },
        label = "breakerStatusColor",
    )
    val borderStroke =
        if (breaker.status == BreakerStatus.TRIPPED) {
            BorderStroke(1.8.dp, extended.breakerCrimson)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onInspect),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = borderStroke,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.width(42.dp),
            ) {
                Text(
                    text = "#${breaker.slotNumber.toString().padStart(2, '0')}",
                    style = MonoCodeStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                )
            }
            BreakerDetailsColumn(breaker = breaker, roomName = roomName, modifier = Modifier.weight(1f))
            BreakerRockerSwitch(breaker = breaker, statusColor = statusColor, onToggleStatus = onToggleStatus)
        }
    }
}

@Composable
private fun BreakerDetailsColumn(breaker: CircuitBreaker, roomName: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = breaker.label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (breaker.isCritical) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = stringResource(R.string.breaker_cd_critical),
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            TactileSpecChip(text = "${breaker.amperage}A/${breaker.voltage}V")
            TactileSpecChip(text = "${breaker.poleCount}P ${breaker.breakerType.shortLabel}")
            if (roomName.isNotBlank()) {
                Text(
                    text = roomName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun BreakerRockerSwitch(breaker: CircuitBreaker, statusColor: Color, onToggleStatus: () -> Unit) {
    val extended = LocalCratePinColors.current
    val haptic = LocalHapticFeedback.current
    val rockerBias by animateFloatAsState(
        targetValue =
        when (breaker.status) {
            BreakerStatus.ON -> 1f
            BreakerStatus.TRIPPED -> 0.5f
            BreakerStatus.OFF -> 0f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "breakerRockerPosition",
    )
    val statusContentColor =
        when (breaker.status) {
            BreakerStatus.ON -> extended.onCircuitEmerald
            BreakerStatus.TRIPPED -> extended.onBreakerCrimson
            BreakerStatus.OFF -> Color.White
        }
    val statusLabel = stringResource(breaker.status.labelRes)
    val semanticsDesc =
        stringResource(R.string.breaker_cd_rocker_semantics, breaker.label, breaker.slotNumber, statusLabel)
    val toggleLabel = stringResource(R.string.breaker_action_toggle_status)

    Box(
        modifier = Modifier
            .width(IntrinsicSize.Max)
            .widthIn(min = 84.dp)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.2.dp, statusColor, RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClickLabel = toggleLabel) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggleStatus()
            }.semantics { contentDescription = semanticsDesc }
            .padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 36.dp)
                    .padding(start = (rockerBias.coerceIn(0f, 1f) * 14f).dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(statusColor)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (breaker.status == BreakerStatus.TRIPPED) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = statusContentColor,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = statusContentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
