package com.photopalette.app

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

internal object PaletteExtractor {
    val FALLBACK = intArrayOf(
        Color.rgb(17, 17, 17),
        Color.rgb(68, 68, 68),
        Color.rgb(136, 136, 136),
        Color.rgb(204, 204, 204),
        Color.rgb(245, 245, 245),
    )

    fun extract(source: Bitmap?): IntArray {
        if (source == null || source.isRecycled || source.width <= 0) {
            return FALLBACK.copyOf()
        }

        val sampleWidth = 96
        val sampleHeight = max(1, (source.height * (sampleWidth / source.width.toFloat())).roundToInt())
        val sampled = Bitmap.createScaledBitmap(source, sampleWidth, sampleHeight, true)
        val buckets = HashMap<Int, Bucket>()

        for (y in 0 until sampled.height) {
            for (x in 0 until sampled.width) {
                val color = sampled.getPixel(x, y)
                if (Color.alpha(color) < 200) continue
                val r = Color.red(color)
                val g = Color.green(color)
                val b = Color.blue(color)
                val key = (quantize(r) shl 16) or (quantize(g) shl 8) or quantize(b)
                val bucket = buckets.getOrPut(key) { Bucket() }
                bucket.count++
                bucket.r += r.toLong()
                bucket.g += g.toLong()
                bucket.b += b.toLong()
            }
        }

        if (sampled !== source) sampled.recycle()

        val candidates = buckets.values.sortedByDescending { it.score() }
        val selected = mutableListOf<Int>()
        candidates.forEach { bucket ->
            val color = bucket.color()
            if (isFarEnough(color, selected)) {
                selected += color
            }
            if (selected.size == 5) return@forEach
        }

        candidates.forEach { bucket ->
            if (selected.size < 5) selected += bucket.color()
        }

        if (selected.isEmpty()) return FALLBACK.copyOf()
        while (selected.size < 5) selected += FALLBACK[selected.size]

        return selected
            .take(5)
            .sortedBy { luminance(it) }
            .toIntArray()
    }

    private fun quantize(value: Int): Int = value / 32

    private fun isFarEnough(color: Int, selected: List<Int>): Boolean {
        return selected.none { existing ->
            val dr = Color.red(color) - Color.red(existing)
            val dg = Color.green(color) - Color.green(existing)
            val db = Color.blue(color) - Color.blue(existing)
            dr * dr + dg * dg + db * db < 2200
        }
    }

    private fun luminance(color: Int): Float {
        return Color.red(color) * 0.299f + Color.green(color) * 0.587f + Color.blue(color) * 0.114f
    }

    private data class Bucket(
        var count: Int = 0,
        var r: Long = 0,
        var g: Long = 0,
        var b: Long = 0,
    ) {
        fun color(): Int {
            if (count == 0) return Color.GRAY
            return Color.rgb((r / count).toInt(), (g / count).toInt(), (b / count).toInt())
        }

        fun score(): Int {
            val color = color()
            val maxChannel = max(Color.red(color), max(Color.green(color), Color.blue(color)))
            val minChannel = minOf(Color.red(color), Color.green(color), Color.blue(color))
            val saturationBoost = abs(maxChannel - minChannel)
            return count * 10 + saturationBoost
        }
    }
}
