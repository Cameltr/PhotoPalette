package com.photopalette.app

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PaletteExtractorTest {
    @Test
    fun extract_withNullBitmap_returnsFallbackPalette() {
        assertArrayEquals(PaletteExtractor.FALLBACK, PaletteExtractor.extract(null))
    }

    @Test
    fun extract_withSolidBitmap_returnsFiveColors() {
        val bitmap = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.rgb(180, 80, 40))

        val palette = PaletteExtractor.extract(bitmap)

        assertEquals(5, palette.size)
    }

    @Test
    fun extract_withTransparentBitmap_usesFallbackColors() {
        val bitmap = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.TRANSPARENT)

        val palette = PaletteExtractor.extract(bitmap)

        assertArrayEquals(PaletteExtractor.FALLBACK, palette)
    }

    @Test
    fun extract_sortsOutputByLuminance() {
        val bitmap = Bitmap.createBitmap(60, 20, Bitmap.Config.ARGB_8888)
        val colors = intArrayOf(
            Color.rgb(245, 245, 245),
            Color.rgb(25, 25, 25),
            Color.rgb(210, 40, 40),
            Color.rgb(40, 180, 70),
            Color.rgb(40, 90, 210),
        )

        colors.forEachIndexed { index, color ->
            for (x in index * 12 until (index + 1) * 12) {
                for (y in 0 until bitmap.height) {
                    bitmap.setPixel(x, y, color)
                }
            }
        }

        val palette = PaletteExtractor.extract(bitmap)

        assertEquals(5, palette.size)
        for (index in 0 until palette.lastIndex) {
            assertTrue(luminance(palette[index]) <= luminance(palette[index + 1]))
        }
    }

    private fun luminance(color: Int): Float {
        return Color.red(color) * 0.299f + Color.green(color) * 0.587f + Color.blue(color) * 0.114f
    }
}
