package io.appfactory.cratepin.platform

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import java.io.File
import java.io.FileOutputStream

/**
 * Renders deterministic high-resolution sample blueprint scenes for first-run Demo Home exploration.
 */
object SamplePhotoRenderer {
    fun renderSampleTotePhoto(targetFile: File, variant: String): String {
        val width = 960
        val height = 720
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        when (variant) {
            "breaker" -> drawBreakerPanelScene(canvas, width.toFloat(), height.toFloat())
            "pegboard" -> drawPegboardScene(canvas, width.toFloat(), height.toFloat())
            else -> drawOpenToteScene(canvas, width.toFloat(), height.toFloat())
        }
        targetFile.parentFile?.mkdirs()
        FileOutputStream(targetFile).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 92, out)
        }
        bmp.recycle()
        return targetFile.absolutePath
    }

    private fun drawOpenToteScene(canvas: Canvas, w: Float, h: Float) {
        canvas.drawColor(Color.rgb(24, 34, 52))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = Color.rgb(45, 58, 82)
        canvas.drawRoundRect(RectF(40f, 40f, w - 40f, h - 40f), 32f, 32f, paint)
        paint.color = Color.rgb(18, 25, 40)
        canvas.drawRoundRect(RectF(72f, 72f, w - 72f, h - 72f), 22f, 22f, paint)
        paint.color = Color.rgb(234, 179, 8)
        canvas.drawRoundRect(RectF(140f, 130f, 340f, 350f), 20f, 20f, paint)
        paint.color = Color.rgb(2, 132, 199)
        canvas.drawRoundRect(RectF(500f, 130f, 820f, 310f), 40f, 40f, paint)
        paint.color = Color.rgb(225, 29, 72)
        canvas.drawCircle(270f, 510f, 95f, paint)
        paint.color = Color.rgb(16, 185, 129)
        canvas.drawRoundRect(RectF(530f, 420f, 810f, 600f), 24f, 24f, paint)
        drawBlueprintOverlayLines(canvas, w, h)
    }

    private fun drawPegboardScene(canvas: Canvas, w: Float, h: Float) {
        canvas.drawColor(Color.rgb(34, 41, 56))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = Color.rgb(71, 85, 105)
        for (gx in 60 until w.toInt() - 40 step 42) {
            for (gy in 60 until h.toInt() - 40 step 42) {
                canvas.drawCircle(gx.toFloat(), gy.toFloat(), 4f, paint)
            }
        }
        paint.color = Color.rgb(234, 179, 8)
        canvas.drawRoundRect(RectF(130f, 140f, 410f, 240f), 16f, 16f, paint)
        canvas.drawRoundRect(RectF(230f, 230f, 310f, 370f), 12f, 12f, paint)
        paint.color = Color.rgb(56, 189, 248)
        canvas.drawRoundRect(RectF(520f, 150f, 840f, 225f), 10f, 10f, paint)
        paint.color = Color.rgb(148, 163, 184)
        for (i in 0 until 4) {
            val x = 180f + i * 165f
            canvas.drawRoundRect(RectF(x, 420f, x + 55f, 620f), 12f, 12f, paint)
        }
    }

    private fun drawBreakerPanelScene(canvas: Canvas, w: Float, h: Float) {
        canvas.drawColor(Color.rgb(20, 28, 42))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = Color.rgb(51, 65, 85)
        canvas.drawRoundRect(RectF(140f, 36f, w - 140f, h - 36f), 20f, 20f, paint)
        paint.color = Color.rgb(15, 23, 42)
        canvas.drawRoundRect(RectF(180f, 70f, w - 180f, h - 70f), 12f, 12f, paint)
        paint.color = Color.rgb(203, 213, 225)
        canvas.drawRoundRect(RectF(w / 2f - 110f, 95f, w / 2f + 110f, 165f), 8f, 8f, paint)
        for (row in 0 until 6) {
            val top = 205f + row * 72f
            val bottom = top + 54f
            paint.color = if (row == 2) Color.rgb(225, 29, 72) else Color.rgb(30, 41, 59)
            canvas.drawRoundRect(RectF(210f, top, w / 2f - 22f, bottom), 6f, 6f, paint)
            paint.color = if (row == 0) Color.rgb(234, 179, 8) else Color.rgb(30, 41, 59)
            canvas.drawRoundRect(RectF(w / 2f + 22f, top, w - 210f, bottom), 6f, 6f, paint)
            paint.color = Color.rgb(148, 163, 184)
            canvas.drawRoundRect(RectF(w / 2f - 66f, top + 12f, w / 2f - 32f, bottom - 12f), 4f, 4f, paint)
            canvas.drawRoundRect(RectF(w / 2f + 32f, top + 12f, w / 2f + 66f, bottom - 12f), 4f, 4f, paint)
        }
    }

    private fun drawBlueprintOverlayLines(canvas: Canvas, w: Float, h: Float) {
        val gridPaint =
            Paint().apply {
                color = Color.argb(42, 56, 189, 248)
                strokeWidth = 1.5f
            }
        for (x in 0 until w.toInt() step 80) {
            canvas.drawLine(x.toFloat(), 0f, x.toFloat(), h, gridPaint)
        }
        for (y in 0 until h.toInt() step 80) {
            canvas.drawLine(0f, y.toFloat(), w, y.toFloat(), gridPaint)
        }
    }
}
