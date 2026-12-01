package io.appfactory.cratepin.platform

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.net.Uri
import androidx.camera.core.ImageProxy
import androidx.exifinterface.media.ExifInterface
import io.appfactory.cratepin.domain.vision.VisualSceneHints
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Safe image decoding, EXIF orientation normalization, CameraX frame extraction,
 * and on-device visual scene color/cluster analysis.
 */
object ImageBitmapUtils {
    private const val MAX_PHOTO_DIM = 1440
    private const val SAMPLE_STEP = 12

    fun decodeOrientedBitmapFromUri(context: Context, uri: Uri, maxDim: Int = MAX_PHOTO_DIM): Bitmap? = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
        }
        val raw =
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        val orientation =
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        raw?.let { scaleDownIfNeeded(applyExifOrientation(it, orientation), maxDim) }
    } catch (_: Exception) {
        null
    } catch (_: OutOfMemoryError) {
        null
    }

    fun decodeFileBitmap(path: String?, maxDim: Int = MAX_PHOTO_DIM): Bitmap? {
        val file = path?.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() && it.length() > 0L }
        return file?.let {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(it.absolutePath, bounds)
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
                }
                val raw = BitmapFactory.decodeFile(it.absolutePath, decodeOpts)
                val orientation =
                    runCatching {
                        ExifInterface(it.absolutePath).getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL,
                        )
                    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
                raw?.let { bmp -> scaleDownIfNeeded(applyExifOrientation(bmp, orientation), maxDim) }
            }.getOrNull()
        }
    }

    fun saveBitmapToPhotosDir(photosDir: File, fileName: String, bitmap: Bitmap): String? = runCatching {
        photosDir.mkdirs()
        val target = File(photosDir, fileName)
        val scaled = scaleDownIfNeeded(bitmap, MAX_PHOTO_DIM)
        FileOutputStream(target).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
        }
        if (scaled !== bitmap && !scaled.isRecycled) {
            scaled.recycle()
        }
        target.absolutePath
    }.getOrNull()

    fun imageProxyToBitmap(imageProxy: ImageProxy): Bitmap? {
        val raw = runCatching { imageProxy.toBitmap() }.getOrNull()
        val rotation = imageProxy.imageInfo.rotationDegrees
        return if (raw == null || rotation == 0) {
            raw
        } else {
            val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
            val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
            if (rotated !== raw && !raw.isRecycled) raw.recycle()
            rotated
        }
    }

    fun enhanceForOcr(source: Bitmap): Bitmap? {
        if (source.isRecycled || source.width <= 0 || source.height <= 0) return null
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val luma = ((Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000)
            val boosted = if (luma > 132) {
                255
            } else if (luma < 85) {
                0
            } else {
                ((luma - 85) * 5).coerceIn(0, 255)
            }
            pixels[i] = Color.rgb(boosted, boosted, boosted)
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, w, 0, 0, w, h)
        }
    }

    fun extractVisualSceneHints(bitmap: Bitmap): VisualSceneHints {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
            return VisualSceneHints()
        }
        val colorBuckets = mutableMapOf<String, Int>()
        var totalLuma = 0f
        var edgeHits = 0
        var samples = 0
        var prevLuma = 128

        for (y in 0 until bitmap.height step SAMPLE_STEP) {
            for (x in 0 until bitmap.width step SAMPLE_STEP) {
                val pixel = bitmap.getPixel(x, y)
                val r = Color.red(pixel)
                val g = Color.green(pixel)
                val b = Color.blue(pixel)
                val luma = (r * 299 + g * 587 + b * 114) / 1000
                totalLuma += luma / 255f
                if (abs(luma - prevLuma) > 36) edgeHits++
                prevLuma = luma
                classifyColorBucket(r, g, b)?.let { bucket ->
                    colorBuckets[bucket] = (colorBuckets[bucket] ?: 0) + 1
                }
                samples++
            }
        }
        val topColors = colorBuckets.entries.sortedByDescending { it.value }.take(3).map { it.key }
        val detailRatio = if (samples > 0) (edgeHits.toFloat() / samples).coerceIn(0f, 1f) else 0f
        val clusters = ((detailRatio * 6f).toInt() + topColors.size).coerceIn(1, 6)
        return VisualSceneHints(
            dominantColors = topColors,
            clusterCount = clusters,
            meanBrightness = if (samples > 0) (totalLuma / samples).coerceIn(0f, 1f) else 0.5f,
            highContrastDetailRatio = detailRatio,
        )
    }

    private fun computeSampleSize(width: Int, height: Int, maxDim: Int): Int {
        val largest = max(width, height).coerceAtLeast(1)
        var sample = 1
        while (largest / sample > maxDim * 2) {
            sample *= 2
        }
        return sample
    }

    private fun classifyColorBucket(r: Int, g: Int, b: Int): String? {
        val spread = max(r, max(g, b)) - min(r, min(g, b))
        val hsv = FloatArray(3)
        if (spread < 38) return null
        Color.RGBToHSV(r, g, b, hsv)
        val hue = hsv[0]
        return when {
            hue < 18f || hue >= 340f -> "RED"
            hue < 42f -> "ORANGE"
            hue < 68f -> "YELLOW"
            hue < 165f -> "GREEN"
            hue < 255f -> "BLUE"
            else -> null
        }
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return bitmap
        }
        val transformed = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (transformed !== bitmap && !bitmap.isRecycled) bitmap.recycle()
        return transformed
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        if (scaled !== bitmap && !bitmap.isRecycled) bitmap.recycle()
        return scaled
    }
}
