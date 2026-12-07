package io.appfactory.cratepin.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.cratepin.R
import io.appfactory.cratepin.domain.model.InventoryItem
import io.appfactory.cratepin.domain.model.StorageBin
import io.appfactory.cratepin.platform.QrBitmapGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun QrStickerPreviewCard(
    bin: StorageBin,
    roomName: String,
    items: List<InventoryItem>,
    onSharePngSticker: () -> Unit,
    onBindCustomQr: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(bin.qrPayload) {
        val next =
            withContext(Dispatchers.Default) {
                QrBitmapGenerator.generateQrBitmap(bin.qrPayload, sizePx = 360)
            }
        qrBitmap = next
    }
    val currentBitmap = qrBitmap
    DisposableEffect(currentBitmap) {
        onDispose {
            if (currentBitmap != null && !currentBitmap.isRecycled) {
                currentBitmap.recycle()
            }
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QrStickerThumbnail(qrBitmap = qrBitmap, label = bin.label)
                StickerMetadataColumn(
                    bin = bin,
                    roomName = roomName,
                    itemCount = items.size,
                    modifier = Modifier.weight(1f),
                )
            }
            StickerActionButtons(onSharePngSticker = onSharePngSticker, onBindCustomQr = onBindCustomQr)
        }
    }
}

@Composable
private fun QrStickerThumbnail(qrBitmap: Bitmap?, label: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.size(116.dp),
    ) {
        if (qrBitmap != null && !qrBitmap.isRecycled) {
            Image(
                bitmap = qrBitmap.asImageBitmap(),
                contentDescription = stringResource(R.string.qr_card_cd_sticker, label),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .background(Color.White)
                    .padding(6.dp),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.qr_card_placeholder),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun StickerMetadataColumn(bin: StorageBin, roomName: String, itemCount: Int, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        EmbossedLabelTapeBadge(codeText = bin.codeTag)
        Text(text = bin.label, style = MaterialTheme.typography.titleMedium)
        Text(
            text = listOf(roomName, bin.shelfPosition).filter { it.isNotBlank() }.joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(R.string.qr_card_items_payload, itemCount, bin.qrPayload),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
        )
    }
}

@Composable
private fun StickerActionButtons(onSharePngSticker: () -> Unit, onBindCustomQr: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onSharePngSticker, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = stringResource(R.string.qr_card_share_button),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
        OutlinedButton(onClick = onBindCustomQr, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
            Text(
                text = stringResource(R.string.qr_card_edit_button),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}
