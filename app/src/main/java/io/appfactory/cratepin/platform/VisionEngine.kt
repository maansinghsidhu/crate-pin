package io.appfactory.cratepin.platform

import android.graphics.Bitmap
import io.appfactory.cratepin.domain.vision.VisualSceneHints

data class VisionScanOutput(
    val engineName: String,
    val rawText: String,
    val qrPayload: String? = null,
    val visualHints: VisualSceneHints = VisualSceneHints(),
)

/**
 * Flavor-isolated on-device OCR + QR/Barcode + Visual Scene analyzer.
 * `foss` uses 100% open-source Tesseract4Android + ZXing Core; `play` uses bundled ML Kit + ZXing fallback.
 */
interface VisionEngine {
    val engineDisplayName: String

    suspend fun analyzeBitmap(
        bitmap: Bitmap,
        withText: Boolean = true,
        withVisualHints: Boolean = false,
    ): VisionScanOutput

    fun close()
}
