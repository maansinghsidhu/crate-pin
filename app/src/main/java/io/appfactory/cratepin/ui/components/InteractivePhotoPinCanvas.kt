package io.appfactory.cratepin.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.appfactory.cratepin.R
import io.appfactory.cratepin.domain.model.PinPoint
import io.appfactory.cratepin.domain.model.PinTone
import io.appfactory.cratepin.ui.theme.CratePinExtendedColors
import io.appfactory.cratepin.ui.theme.LocalCratePinColors
import io.appfactory.cratepin.ui.theme.MonoCodeStyle
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Interactive Blueprint Photo-Pinning Canvas with pinch-zoom, coordinate grid overlay,
 * spring-physics pin drops, radar pulse rings, and draggable 48dp tactile pins.
 */
@Composable
fun InteractivePhotoPinCanvas(
    photoBitmap: Bitmap?,
    pins: List<PinPoint>,
    isAddPinMode: Boolean,
    emptyHintTitle: String,
    onAddPinAt: (Float, Float) -> Unit,
    onSelectPin: (String) -> Unit,
    onMovePin: (String, Float, Float) -> Unit,
    onAttachPhoto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var lastDroppedCoord by remember { mutableStateOf<Offset?>(null) }
    var activeDragCoord by remember { mutableStateOf<Offset?>(null) }
    val pulseRadius = remember { Animatable(0f) }

    val latestAddPinMode by rememberUpdatedState(isAddPinMode)
    val latestOnAddPinAt by rememberUpdatedState(onAddPinAt)

    LaunchedEffect(lastDroppedCoord) {
        if (lastDroppedCoord != null) {
            pulseRadius.snapTo(0f)
            pulseRadius.animateTo(1f, animationSpec = tween(durationMillis = 520))
            lastDroppedCoord = null
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(310.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(1.2.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
            .pinCanvasTransformGestures(
                getScale = { zoomScale },
                getPan = { panOffset },
                onTransform = { nextScale, nextPan ->
                    zoomScale = nextScale
                    panOffset = nextPan
                },
            )
            .pointerInput(Unit) {
                detectTapGestures { tapOffset ->
                    if (!latestAddPinMode) return@detectTapGestures
                    val norm = toNormalizedPoint(tapOffset, size.width, size.height, panOffset, zoomScale)
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    lastDroppedCoord = norm
                    latestOnAddPinAt(norm.x, norm.y)
                }
            },
    ) {
        PinCanvasSceneContent(
            photoBitmap = photoBitmap,
            pins = pins,
            zoomScale = zoomScale,
            panOffset = panOffset,
            lastDroppedCoord = lastDroppedCoord,
            pulseProgress = pulseRadius.value,
            canvasWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f),
            canvasHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f),
            touchBoxPx = with(density) { 48.dp.toPx() },
            emptyHintTitle = emptyHintTitle,
            onSelectPin = onSelectPin,
            onMovePin = onMovePin,
            onDragCoordChange = { activeDragCoord = it },
        )
        PinCanvasHudOverlay(
            zoomScale = zoomScale,
            hasPhoto = photoBitmap != null,
            isAddPinMode = isAddPinMode,
            readoutCoord = activeDragCoord ?: lastDroppedCoord,
            onResetZoom = {
                zoomScale = 1f
                panOffset = Offset.Zero
            },
            onAttachPhoto = onAttachPhoto,
        )
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.PinCanvasHudOverlay(
    zoomScale: Float,
    hasPhoto: Boolean,
    isAddPinMode: Boolean,
    readoutCoord: Offset?,
    onResetZoom: () -> Unit,
    onAttachPhoto: () -> Unit,
) {
    PinCanvasHudControls(
        zoomScale = zoomScale,
        hasPhoto = hasPhoto,
        onResetZoom = onResetZoom,
        onAttachPhoto = onAttachPhoto,
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(8.dp),
    )
    if (isAddPinMode) {
        PinDropActiveBanner(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp),
        )
    }
    if (readoutCoord != null) {
        CrosshairCoordPill(
            coord = readoutCoord,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp),
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun PinCanvasSceneContent(
    photoBitmap: Bitmap?,
    pins: List<PinPoint>,
    zoomScale: Float,
    panOffset: Offset,
    lastDroppedCoord: Offset?,
    pulseProgress: Float,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    touchBoxPx: Float,
    emptyHintTitle: String,
    onSelectPin: (String) -> Unit,
    onMovePin: (String, Float, Float) -> Unit,
    onDragCoordChange: (Offset?) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer(
                scaleX = zoomScale,
                scaleY = zoomScale,
                translationX = panOffset.x,
                translationY = panOffset.y,
            ),
    ) {
        PhotoOrBlueprintBackdrop(photoBitmap = photoBitmap, emptyHintTitle = emptyHintTitle)
        ReticleAndPulseOverlay(lastDroppedCoord = lastDroppedCoord, pulseProgress = pulseProgress)
        pins.forEach { pin ->
            KeyedPinMarker(
                pin = pin,
                canvasWidthPx = canvasWidthPx,
                canvasHeightPx = canvasHeightPx,
                touchBoxPx = touchBoxPx,
                zoomScale = zoomScale,
                onSelect = { onSelectPin(pin.id) },
                onMove = { newX, newY -> onMovePin(pin.id, newX, newY) },
                onDragCoordChange = onDragCoordChange,
            )
        }
    }
}

@Composable
private fun PhotoOrBlueprintBackdrop(photoBitmap: Bitmap?, emptyHintTitle: String) {
    val extended = LocalCratePinColors.current
    if (photoBitmap != null && !photoBitmap.isRecycled) {
        Image(
            bitmap = photoBitmap.asImageBitmap(),
            contentDescription = stringResource(R.string.canvas_cd_annotated_photo),
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
        )
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawEmptyBlueprintCanvas(extended.gridHairline, extended.blueprintCyan)
            }
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddPhotoAlternate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp),
                )
                Text(text = emptyHintTitle, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = stringResource(R.string.canvas_empty_backdrop_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ReticleAndPulseOverlay(lastDroppedCoord: Offset?, pulseProgress: Float) {
    val cyan = LocalCratePinColors.current.blueprintCyan
    Canvas(modifier = Modifier.fillMaxSize()) {
        val tickColor = cyan.copy(alpha = 0.45f)
        for (step in 1..3) {
            val frac = step * 0.25f
            val xPos = size.width * frac
            val yPos = size.height * frac
            drawLine(tickColor, Offset(xPos, 0f), Offset(xPos, 8.dp.toPx()), 1.5f)
            drawLine(tickColor, Offset(0f, yPos), Offset(8.dp.toPx(), yPos), 1.5f)
        }
        lastDroppedCoord?.let { norm ->
            if (norm.x.isFinite() && norm.y.isFinite()) {
                val center = Offset(norm.x * size.width, norm.y * size.height)
                val radius = 10.dp.toPx() + (38.dp.toPx() * pulseProgress)
                drawCircle(
                    color = cyan.copy(alpha = (1f - pulseProgress).coerceIn(0f, 1f)),
                    radius = radius,
                    center = center,
                )
            }
        }
    }
}

@Composable
private fun PinCanvasHudControls(
    zoomScale: Float,
    hasPhoto: Boolean,
    onResetZoom: () -> Unit,
    onAttachPhoto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (zoomScale > 1.05f) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = String.format(Locale.US, "%.1fx", zoomScale),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                    IconButton(onClick = onResetZoom, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.CenterFocusStrong,
                            contentDescription = stringResource(R.string.canvas_cd_reset_zoom),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onAttachPhoto),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = stringResource(R.string.canvas_cd_attach_or_change_photo),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(
                            if (hasPhoto) R.string.canvas_change_photo else R.string.canvas_attach_photo,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun PinDropActiveBanner(modifier: Modifier = Modifier) {
    val extended = LocalCratePinColors.current
    Surface(shape = RoundedCornerShape(8.dp), color = extended.labelTapeAmber, modifier = modifier) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = null,
                tint = extended.onLabelTapeAmber,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = stringResource(R.string.canvas_pin_drop_active),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = extended.onLabelTapeAmber,
            )
        }
    }
}

@Composable
private fun CrosshairCoordPill(coord: Offset, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Text(
            text = String.format(Locale.US, "X:%.2f Y:%.2f", coord.x, coord.y),
            style = MonoCodeStyle,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun KeyedPinMarker(
    pin: PinPoint,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    touchBoxPx: Float,
    zoomScale: Float,
    onSelect: () -> Unit,
    onMove: (Float, Float) -> Unit,
    onDragCoordChange: (Offset?) -> Unit,
) {
    androidx.compose.runtime.key(pin.id) {
        val haptic = LocalHapticFeedback.current
        val extended = LocalCratePinColors.current
        val latestOnMove by rememberUpdatedState(onMove)
        val latestOnSelect by rememberUpdatedState(onSelect)
        val latestOnDragCoordChange by rememberUpdatedState(onDragCoordChange)
        var dragOffset by remember(pin.x, pin.y) { mutableStateOf(Offset.Zero) }
        val dropScale = rememberPinDropScale(pin.id)
        val (pinColor, contentColor) = pinColorsForTone(pin.tone, extended)
        val safePinX = pin.x.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0.5f
        val safePinY = pin.y.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0.5f
        val safeWidth = canvasWidthPx.takeIf { it.isFinite() && it > 0f } ?: 1f
        val safeHeight = canvasHeightPx.takeIf { it.isFinite() && it > 0f } ?: 1f
        val safeTouchBox = touchBoxPx.takeIf { it.isFinite() && it >= 0f } ?: 0f
        val rawXPx = safePinX * safeWidth + dragOffset.x - safeTouchBox / 2f
        val rawYPx = safePinY * safeHeight + dragOffset.y - safeTouchBox / 2f
        val xPx = if (rawXPx.isFinite()) rawXPx.roundToInt() else 0
        val yPx = if (rawYPx.isFinite()) rawYPx.roundToInt() else 0
        val scaleFactor = (if (pin.isSelected) 1.18f else 1f) * dropScale

        val pinDesc = stringResource(R.string.canvas_cd_pin_semantics, pin.badgeText, pin.title)

        Box(
            modifier = Modifier
                .absoluteOffset { IntOffset(xPx, yPx) }
                .size(48.dp)
                .semantics {
                    contentDescription = pinDesc
                }
                .pointerInput(pin.id) { detectTapGestures { latestOnSelect() } }
                .pinDragGestures(
                    pinId = pin.id,
                    safePinX = safePinX,
                    safePinY = safePinY,
                    safeWidth = safeWidth,
                    safeHeight = safeHeight,
                    zoomScale = zoomScale,
                    getDragOffset = { dragOffset },
                    onUpdateDragOffset = { dragOffset = it },
                    onDragCoordChange = latestOnDragCoordChange,
                    onMove = latestOnMove,
                ),
            contentAlignment = Alignment.Center,
        ) {
            PinDotBadge(
                badgeText = pin.badgeText,
                pinColor = pinColor,
                contentColor = contentColor,
                isSelected = pin.isSelected,
                scaleFactor = scaleFactor,
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun Modifier.pinDragGestures(
    pinId: String,
    safePinX: Float,
    safePinY: Float,
    safeWidth: Float,
    safeHeight: Float,
    zoomScale: Float,
    getDragOffset: () -> Offset,
    onUpdateDragOffset: (Offset) -> Unit,
    onDragCoordChange: (Offset?) -> Unit,
    onMove: (Float, Float) -> Unit,
): Modifier {
    val haptic = LocalHapticFeedback.current
    return pointerInput(pinId, safeWidth, safeHeight, zoomScale) {
        var lastTickDistance = 0f
        detectDragGestures(
            onDragStart = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                lastTickDistance = 0f
                onDragCoordChange(Offset(safePinX, safePinY))
            },
            onDrag = { change, dragAmount ->
                change.consume()
                val safeZoom = zoomScale.takeIf { it.isFinite() && it > 0f } ?: 1f
                val updatedOffset =
                    if (dragAmount.x.isFinite() && dragAmount.y.isFinite()) {
                        getDragOffset() + Offset(dragAmount.x / safeZoom, dragAmount.y / safeZoom)
                    } else {
                        getDragOffset()
                    }
                onUpdateDragOffset(updatedOffset)
                val dragX = ((safePinX * safeWidth + updatedOffset.x) / safeWidth)
                    .takeIf { it.isFinite() }?.coerceIn(0.04f, 0.96f) ?: safePinX
                val dragY = ((safePinY * safeHeight + updatedOffset.y) / safeHeight)
                    .takeIf { it.isFinite() }?.coerceIn(0.06f, 0.94f) ?: safePinY
                onDragCoordChange(Offset(dragX, dragY))
                lastTickDistance += dragAmount.getDistance()
                if (lastTickDistance >= 42f) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    lastTickDistance = 0f
                }
            },
            onDragEnd = {
                val offset = getDragOffset()
                val rawX = (safePinX * safeWidth + offset.x) / safeWidth
                val rawY = (safePinY * safeHeight + offset.y) / safeHeight
                onUpdateDragOffset(Offset.Zero)
                onDragCoordChange(null)
                val finalX = rawX.takeIf { it.isFinite() }?.coerceIn(0.04f, 0.96f) ?: safePinX
                val finalY = rawY.takeIf { it.isFinite() }?.coerceIn(0.06f, 0.94f) ?: safePinY
                onMove(finalX, finalY)
            },
            onDragCancel = {
                onUpdateDragOffset(Offset.Zero)
                onDragCoordChange(null)
            },
        )
    }
}

@Composable
private fun rememberPinDropScale(pinId: String): Float {
    val dropScale = remember { Animatable(0.4f) }
    LaunchedEffect(pinId) {
        dropScale.animateTo(
            targetValue = 1f,
            animationSpec =
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
        )
    }
    return dropScale.value
}

private fun pinColorsForTone(tone: PinTone, extended: CratePinExtendedColors): Pair<Color, Color> = when (tone) {
    PinTone.CYAN -> extended.blueprintCyan to extended.onBlueprintCyan
    PinTone.AMBER -> extended.labelTapeAmber to extended.onLabelTapeAmber
    PinTone.CRIMSON -> extended.breakerCrimson to extended.onBreakerCrimson
    PinTone.EMERALD -> extended.circuitEmerald to extended.onCircuitEmerald
}

@Composable
private fun PinDotBadge(
    badgeText: String,
    pinColor: Color,
    contentColor: Color,
    isSelected: Boolean,
    scaleFactor: Float,
) {
    Surface(
        modifier = Modifier
            .defaultMinSize(minWidth = 30.dp, minHeight = 30.dp)
            .graphicsLayer(scaleX = scaleFactor, scaleY = scaleFactor),
        shape = CircleShape,
        color = pinColor,
        border = BorderStroke(if (isSelected) 2.5.dp else 1.8.dp, Color.White),
        shadowElevation = if (isSelected) 6.dp else 3.dp,
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = badgeText.take(3),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

private fun Modifier.pinCanvasTransformGestures(
    getScale: () -> Float,
    getPan: () -> Offset,
    onTransform: (Float, Offset) -> Unit,
): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        do {
            val event = awaitPointerEvent()
            val pressedCount = event.changes.count { it.pressed }
            val zoomChange = event.calculateZoom()
            val panChange = event.calculatePan()
            val isMultiTouch = pressedCount >= 2 || event.calculateCentroidSize(useCurrent = false) > 0f
            val currentScale = getScale()
            if ((isMultiTouch && zoomChange != 1f) || currentScale > 1.01f) {
                val updated = applyPinCanvasTransform(currentScale, getPan(), panChange, zoomChange, size)
                onTransform(updated.first, updated.second)
                event.changes.forEach { if (it.pressed) it.consume() }
            }
        } while (event.changes.any { it.pressed })
    }
}

private fun applyPinCanvasTransform(
    currentScale: Float,
    currentPan: Offset,
    panDelta: Offset,
    zoomDelta: Float,
    viewportSize: androidx.compose.ui.unit.IntSize,
): Pair<Float, Offset> {
    val nextScale = (currentScale * zoomDelta).coerceIn(1f, 4f)
    if (nextScale <= 1.01f) return nextScale to Offset.Zero
    val maxX = ((nextScale - 1f) * viewportSize.width) / 2f
    val maxY = ((nextScale - 1f) * viewportSize.height) / 2f
    val nextPan =
        Offset(
            x = (currentPan.x + panDelta.x).coerceIn(-maxX, maxX),
            y = (currentPan.y + panDelta.y).coerceIn(-maxY, maxY),
        )
    return nextScale to nextPan
}

private fun toNormalizedPoint(
    tapOffset: Offset,
    widthPx: Int,
    heightPx: Int,
    panOffset: Offset,
    zoomScale: Float,
): Offset {
    val centerX = widthPx / 2f
    val centerY = heightPx / 2f
    val contentX = ((tapOffset.x - centerX - panOffset.x) / zoomScale) + centerX
    val contentY = ((tapOffset.y - centerY - panOffset.y) / zoomScale) + centerY
    return Offset(
        x = (contentX / widthPx.toFloat().coerceAtLeast(1f)).coerceIn(0.04f, 0.96f),
        y = (contentY / heightPx.toFloat().coerceAtLeast(1f)).coerceIn(0.06f, 0.94f),
    )
}

private fun DrawScope.drawEmptyBlueprintCanvas(gridColor: Color, accentColor: Color) {
    val step = 28.dp.toPx()
    var x = 0f
    while (x <= size.width) {
        drawLine(gridColor.copy(alpha = 0.7f), Offset(x, 0f), Offset(x, size.height), 1f)
        x += step
    }
    var y = 0f
    while (y <= size.height) {
        drawLine(gridColor.copy(alpha = 0.7f), Offset(0f, y), Offset(size.width, y), 1f)
        y += step
    }
    val pad = 12.dp.toPx()
    drawRect(
        color = accentColor.copy(alpha = 0.25f),
        topLeft = Offset(pad, pad),
        size = Size(size.width - pad * 2f, size.height - pad * 2f),
        style = Stroke(width = 1.5f),
    )
}
