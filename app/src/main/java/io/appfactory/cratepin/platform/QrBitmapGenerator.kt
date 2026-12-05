package io.appfactory.cratepin.platform

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.WriterException
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import io.appfactory.cratepin.domain.model.StorageBin

/**
 * Offline ZXing QR generator + single tactile sticker card PNG renderer.
 */
object QrBitmapGenerator {
    private const val MAX_QR_PAYLOAD_BYTES = 1800
    private const val DEFAULT_QR_PAYLOAD = "cratepin://bin/empty"
    private const val STICKER_SUMMARY_LINE_CHARS = 34
    private const val STICKER_SUMMARY_MAX_LINES = 4

    fun generateQrBitmap(
        payload: String,
        sizePx: Int = 512,
        darkColor: Int = Color.rgb(13, 21, 38),
        lightColor: Int = Color.WHITE,
    ): Bitmap? {
        if (sizePx <= 0) return null
        val safePayload =
            truncateUtf8(payload.ifBlank { DEFAULT_QR_PAYLOAD }, MAX_QR_PAYLOAD_BYTES)
                .ifBlank { DEFAULT_QR_PAYLOAD }
        return encodeQrMatrix(safePayload, sizePx)?.let { matrix ->
            renderMatrixToBitmap(matrix, sizePx, darkColor, lightColor)
        }
    }

    private fun encodeQrMatrix(payload: String, sizePx: Int): com.google.zxing.common.BitMatrix? {
        val hints =
            mapOf(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 1,
            )
        return try {
            QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        } catch (_: WriterException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private fun renderMatrixToBitmap(
        matrix: com.google.zxing.common.BitMatrix,
        sizePx: Int,
        darkColor: Int,
        lightColor: Int,
    ): Bitmap? = try {
        val pixels = IntArray(sizePx * sizePx) { idx ->
            if (matrix[idx % sizePx, idx / sizePx]) darkColor else lightColor
        }
        Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        }
    } catch (_: OutOfMemoryError) {
        null
    }

    internal fun truncateUtf8(input: String, maxBytes: Int): String {
        if (maxBytes <= 0 || input.isEmpty()) return ""
        var byteCount = 0
        var index = 0
        while (index < input.length) {
            val cp = input.codePointAt(index)
            val cpBytes =
                when {
                    cp <= 0x7F -> 1
                    cp <= 0x7FF -> 2
                    cp <= 0xFFFF -> 3
                    else -> 4
                }
            if (byteCount + cpBytes > maxBytes) break
            byteCount += cpBytes
            index += Character.charCount(cp)
        }
        return if (index == input.length) input else input.substring(0, index)
    }

    fun renderStickerCardBitmap(bin: StorageBin, roomName: String, itemSummary: String): Bitmap {
        val width = 840
        val height = 480
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        val borderPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(13, 21, 38)
                style = Paint.Style.STROKE
                strokeWidth = 6f
            }
        canvas.drawRoundRect(RectF(12f, 12f, width - 12f, height - 12f), 20f, 20f, borderPaint)

        val headerPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(2, 132, 199)
            }
        canvas.drawRect(12f, 12f, width - 12f, 74f, headerPaint)

        val tapePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(234, 179, 8)
            }
        canvas.drawRoundRect(RectF(32f, 22f, 260f, 64f), 8f, 8f, tapePaint)

        val codePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(26, 20, 0)
                typeface = Typeface.MONOSPACE
                textSize = 26f
                isFakeBoldText = true
            }
        canvas.drawText(bin.codeTag.take(16), 46f, 52f, codePaint)

        val brandPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                typeface = Typeface.DEFAULT_BOLD
                textSize = 24f
            }
        canvas.drawText("CRATEPIN", width - 160f, 52f, brandPaint)

        val qrBmp = generateQrBitmap(bin.qrPayload, sizePx = 320)
        if (qrBmp != null) {
            canvas.drawBitmap(qrBmp, 36f, 108f, null)
            qrBmp.recycle()
        }

        val titlePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 23, 42)
                typeface = Typeface.DEFAULT_BOLD
                textSize = 36f
            }
        canvas.drawText(bin.label.take(24), 386f, 152f, titlePaint)

        val metaPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(71, 85, 105)
                textSize = 24f
            }
        val locText =
            listOf(roomName, bin.shelfPosition).filter { it.isNotBlank() }.joinToString(" · ")
        canvas.drawText(locText.take(36), 386f, 196f, metaPaint)

        val bodyPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(30, 41, 59)
                textSize = 21f
            }
        val cappedSummary = itemSummary.take(STICKER_SUMMARY_LINE_CHARS * STICKER_SUMMARY_MAX_LINES)
        cappedSummary.chunked(STICKER_SUMMARY_LINE_CHARS).take(STICKER_SUMMARY_MAX_LINES).forEachIndexed { idx, line ->
            canvas.drawText(line, 386f, 250f + idx * 30f, bodyPaint)
        }
        return bmp
    }
}
