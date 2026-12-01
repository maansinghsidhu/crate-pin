package io.appfactory.cratepin.platform

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object CratePinShareHelper {
    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String): Boolean = runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent =
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        val chooser =
            Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        context.startActivity(chooser)
        true
    }.getOrDefault(false)

    fun writeBitmapExport(context: Context, bitmap: Bitmap, fileName: String): File {
        val outDir = File(context.filesDir, "exports").apply { mkdirs() }
        val safeName = sanitizeExportFileName(fileName, fallback = "sticker.png")
        val file = File(outDir, safeName)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        return file
    }

    fun sanitizeExportFileName(raw: String, fallback: String = "export"): String {
        val base = File(raw).name
        val cleaned = base.replace(Regex("[^A-Za-z0-9._-]"), "_").trimStart('.')
        return cleaned.ifBlank { fallback }
    }
}
