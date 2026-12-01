package io.appfactory.cratepin.platform

import android.content.Context
import android.graphics.Bitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.googlecode.tesseract.android.TessBaseAPI
import io.appfactory.cratepin.domain.vision.VisualSceneHints
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * 100% open-source FOSS OCR + QR/Barcode engine powered by Apache-2.0 Tesseract4Android
 * and Apache-2.0 ZXing Core. Zero proprietary Google blobs.
 */
class FossVisionEngine(private val context: Context) : VisionEngine {
    override val engineDisplayName: String = "Tesseract 5 + ZXing (FOSS)"

    private val initMutex = Mutex()
    private val tessLock = Any()
    private val barcodeLock = Any()
    private var tessApi: TessBaseAPI? = null
    private var initAttempted: Boolean = false

    @Volatile
    private var isClosing: Boolean = false
    private var barcodePixelBuffer: IntArray = IntArray(0)

    private val barcodeReader =
        MultiFormatReader().apply {
            setHints(
                mapOf(
                    DecodeHintType.TRY_HARDER to true,
                    DecodeHintType.POSSIBLE_FORMATS to
                        listOf(
                            BarcodeFormat.QR_CODE,
                            BarcodeFormat.DATA_MATRIX,
                            BarcodeFormat.CODE_128,
                            BarcodeFormat.CODE_39,
                            BarcodeFormat.EAN_13,
                            BarcodeFormat.UPC_A,
                        ),
                ),
            )
        }

    override suspend fun analyzeBitmap(bitmap: Bitmap, withText: Boolean, withVisualHints: Boolean): VisionScanOutput =
        withContext(Dispatchers.Default) {
            val qr = decodeQrZxing(bitmap)
            val ocrText = if (withText) runTesseractOcr(bitmap) else ""
            val hints = if (withVisualHints) ImageBitmapUtils.extractVisualSceneHints(bitmap) else VisualSceneHints()
            VisionScanOutput(
                engineName = engineDisplayName,
                rawText = ocrText,
                qrPayload = qr,
                visualHints = hints,
            )
        }

    override fun close() {
        isClosing = true
        synchronized(tessLock) {
            runCatching { tessApi?.recycle() }
            tessApi = null
            initAttempted = false
        }
        synchronized(barcodeLock) {
            barcodePixelBuffer = IntArray(0)
        }
    }

    private suspend fun ensureTesseract(): TessBaseAPI? {
        synchronized(tessLock) {
            if (isClosing) return null
            if (initAttempted) return tessApi
        }
        return initMutex.withLock {
            synchronized(tessLock) {
                if (isClosing) return@withLock null
                if (initAttempted) return@withLock tessApi
            }
            val loaded = withContext(Dispatchers.IO) { loadTesseractApi() }
            synchronized(tessLock) {
                if (isClosing) {
                    runCatching { loaded?.recycle() }
                    null
                } else {
                    initAttempted = true
                    tessApi = loaded
                    loaded
                }
            }
        }
    }

    private fun loadTesseractApi(): TessBaseAPI? = try {
        val tessDir = File(context.filesDir, "tesseract")
        val tessDataDir = File(tessDir, "tessdata").apply { mkdirs() }
        val trainedFile = File(tessDataDir, "eng.traineddata")
        val minExpectedBytes = 1_000_000L
        if (!trainedFile.exists() || trainedFile.length() < minExpectedBytes) {
            val tmpFile = File(tessDataDir, "eng.traineddata.tmp")
            context.assets.open("tessdata/eng.traineddata").use { input ->
                FileOutputStream(tmpFile).use { output -> input.copyTo(output) }
            }
            if (trainedFile.exists()) trainedFile.delete()
            if (!tmpFile.renameTo(trainedFile)) {
                tmpFile.copyTo(trainedFile, overwrite = true)
                tmpFile.delete()
            }
        }
        TessBaseAPI().apply {
            val ok = init(tessDir.absolutePath, "eng")
            if (!ok) {
                recycle()
                return null
            }
            pageSegMode = TessBaseAPI.PageSegMode.PSM_AUTO
        }
    } catch (_: IOException) {
        null
    } catch (_: IllegalStateException) {
        null
    } catch (_: UnsatisfiedLinkError) {
        null
    } catch (_: NoClassDefFoundError) {
        null
    }

    private suspend fun runTesseractOcr(bitmap: Bitmap): String {
        val valid = !bitmap.isRecycled && bitmap.width > 0 && bitmap.height > 0
        if (!valid || ensureTesseract() == null) return ""
        val firstPass = recognizeText(bitmap)
        if (firstPass.length >= 12) return firstPass
        val boosted = ImageBitmapUtils.enhanceForOcr(bitmap) ?: return firstPass
        return try {
            val secondPass = recognizeText(boosted)
            if (secondPass.length > firstPass.length) secondPass else firstPass
        } finally {
            if (!boosted.isRecycled) boosted.recycle()
        }
    }

    private fun recognizeText(bitmap: Bitmap): String = try {
        synchronized(tessLock) {
            val api = tessApi ?: return@synchronized ""
            api.setImage(bitmap)
            api.utF8Text.orEmpty().trim()
        }
    } catch (_: IllegalStateException) {
        ""
    } catch (_: UnsatisfiedLinkError) {
        ""
    }

    private fun decodeQrZxing(bitmap: Bitmap): String? {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return null
        val w = bitmap.width
        val h = bitmap.height
        return synchronized(barcodeLock) {
            try {
                val needed = w * h
                if (needed > MAX_PIXELS) return@synchronized null
                if (barcodePixelBuffer.size != needed) barcodePixelBuffer = IntArray(needed)
                bitmap.getPixels(barcodePixelBuffer, 0, w, 0, 0, w, h)
                val source = RGBLuminanceSource(w, h, barcodePixelBuffer)
                barcodeReader.decodeWithState(BinaryBitmap(HybridBinarizer(source))).text
            } catch (_: NotFoundException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            } catch (_: IllegalStateException) {
                null
            } catch (_: OutOfMemoryError) {
                barcodePixelBuffer = IntArray(0)
                null
            } finally {
                barcodeReader.reset()
                if (barcodePixelBuffer.size > RETAINED_PIXEL_LIMIT) {
                    barcodePixelBuffer = IntArray(0)
                }
            }
        }
    }

    private companion object {
        const val MAX_PIXELS = 4_000_000
        const val RETAINED_PIXEL_LIMIT = 1_500_000
    }
}
