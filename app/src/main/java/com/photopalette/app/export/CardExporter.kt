package com.photopalette.app.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal class CardExporter(private val context: Context) {
    @Throws(IOException::class)
    fun save(bitmap: Bitmap, exportPng: Boolean, jpegQuality: Int = 94): Uri? {
        val extension = if (exportPng) ".png" else ".jpg"
        val mimeType = if (exportPng) "image/png" else "image/jpeg"
        val format = if (exportPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        val quality = if (exportPng) 100 else jpegQuality.coerceIn(80, 100)
        val fileName = "PhotoPalette_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}$extension"

        if (Build.VERSION.SDK_INT >= 29) {
            return saveToMediaStore(fileName, mimeType, format, quality, bitmap)
        }

        @Suppress("DEPRECATION")
        val directory = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "PhotoPalette")
        if (!directory.exists() && !directory.mkdirs()) return null
        val file = File(directory, fileName)
        FileOutputStream(file).use { output: OutputStream ->
            if (!bitmap.compress(format, quality, output)) return null
        }
        @Suppress("DEPRECATION")
        context.sendBroadcast(Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, Uri.fromFile(file)))
        return Uri.fromFile(file)
    }

    private fun saveToMediaStore(
        fileName: String,
        mimeType: String,
        format: Bitmap.CompressFormat,
        quality: Int,
        bitmap: Bitmap,
    ): Uri? {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, mimeType)
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/PhotoPalette")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        context.contentResolver.openOutputStream(uri).use { output ->
            if (output == null || !bitmap.compress(format, quality, output)) return null
        }
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        context.contentResolver.update(uri, values, null, null)
        return uri
    }
}
