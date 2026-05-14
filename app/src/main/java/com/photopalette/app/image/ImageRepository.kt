package com.photopalette.app.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.photopalette.app.exif.ExifMetadataReader
import com.photopalette.app.model.PhotoMetadata
import com.photopalette.app.palette.PaletteExtractor
import java.io.IOException
import kotlin.math.roundToInt

internal class ImageRepository(private val context: Context) {
    fun loadImage(uri: Uri, targetSize: Int = 2200, colorCount: Int = PaletteExtractor.DEFAULT_COLOR_COUNT): LoadedImage {
        val bitmap = decodeBitmap(uri, targetSize)
        return LoadedImage(
            bitmap = bitmap,
            palette = PaletteExtractor.extract(bitmap, colorCount),
            metadata = ExifMetadataReader.read(context, uri),
        )
    }

    fun extractPalette(bitmap: Bitmap, colorCount: Int = PaletteExtractor.DEFAULT_COLOR_COUNT): IntArray {
        return PaletteExtractor.extract(bitmap, colorCount)
    }

    @Throws(IOException::class)
    private fun decodeBitmap(imageUri: Uri, targetSize: Int): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(imageUri).use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        }

        val maxSize = maxOf(bounds.outWidth, bounds.outHeight)
        var sampleSize = 1
        while (maxSize / sampleSize > targetSize) sampleSize *= 2

        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        context.contentResolver.openInputStream(imageUri).use { input ->
            return BitmapFactory.decodeStream(input, null, options) ?: throw IOException("Bitmap decode returned null")
        }
    }
}

internal data class LoadedImage(
    val bitmap: Bitmap,
    val palette: IntArray,
    val metadata: PhotoMetadata,
)
