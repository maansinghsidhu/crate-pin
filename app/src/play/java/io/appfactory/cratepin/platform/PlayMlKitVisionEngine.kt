package io.appfactory.cratepin.platform

import android.graphics.Bitmap
import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import io.appfactory.cratepin.domain.vision.VisualSceneHints
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Play-flavor on-device ML Kit Text v2 + Barcode Scanning engine with ZXing QR fallback.
 */
class PlayMlKitVisionEngine : VisionEngine {
    override val engineDisplayName: String = "ML Kit Text v2 + QR (Play)"

    private val textRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    private val barcodeScanner by lazy {
        val options =
            BarcodeScannerOptions
                .Builder()
                .setBarcodeFormats(
                    Barcode.FORMAT_QR_CODE,
                    Barcode.FORMAT_DATA_MATRIX,
                    Barcode.FORMAT_CODE_128,
                    Barcode.FORMAT_CODE_39,
                    Barcode.FORMAT_EAN_13,
                    Barcode.FORMAT_UPC_A,
                ).build()
        BarcodeScanning.getClient(options)
    }

    private val zxingFallback =
        MultiFormatReader().apply {
            setHints(
                mapOf(
                    DecodeHintType.TRY_HARDER to true,
                    DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE, BarcodeFormat.CODE_128),
                ),
            )
        }

    override suspend fun analyzeBitmap(bitmap: Bitmap, withText: Boolean, withVisualHints: Boolean): VisionScanOutput =
        withContext(Dispatchers.Default) {
            if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
                return@withContext VisionScanOutput(engineDisplayName, "", null, VisualSceneHints())
            }
            val image = InputImage.fromBitmap(bitmap, 0)
            val qr = detectBarcode(image) ?: decodeZxingFallback(bitmap)
            val text = if (withText) detectText(image) else ""
            val hints = if (withVisualHints) ImageBitmapUtils.extractVisualSceneHints(bitmap) else VisualSceneHints()
            VisionScanOutput(
                engineName = engineDisplayName,
                rawText = text,
                qrPayload = qr,
                visualHints = hints,
            )
        }

    override fun close() {
        runCatching { textRecognizer.close() }
        runCatching { barcodeScanner.close() }
    }

    private suspend fun detectText(image: InputImage): String = try {
        textRecognizer.process(image).await().text.trim()
    } catch (_: MlKitException) {
        ""
    } catch (_: IllegalStateException) {
        ""
    } catch (_: UnsatisfiedLinkError) {
        ""
    }

    private suspend fun detectBarcode(image: InputImage): String? = try {
        barcodeScanner
            .process(image)
            .await()
            .firstOrNull { !it.rawValue.isNullOrBlank() }
            ?.rawValue
    } catch (_: MlKitException) {
        null
    } catch (_: IllegalStateException) {
        null
    } catch (_: UnsatisfiedLinkError) {
        null
    }

    private fun decodeZxingFallback(bitmap: Bitmap): String? {
        val w = bitmap.width
        val h = bitmap.height
        return try {
            if (bitmap.isRecycled || w <= 0 || h <= 0 || w * h > 4_000_000) return null
            val pixels = IntArray(w * h)
            bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
            val source = RGBLuminanceSource(w, h, pixels)
            zxingFallback.decodeWithState(BinaryBitmap(HybridBinarizer(source))).text
        } catch (_: NotFoundException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: IllegalStateException) {
            null
        } catch (_: OutOfMemoryError) {
            null
        } finally {
            zxingFallback.reset()
        }
    }
}
