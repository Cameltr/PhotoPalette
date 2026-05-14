package com.photopalette.app.palette

import android.graphics.Bitmap
import android.graphics.Color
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

    fun extract(source: Bitmap?, colorCount: Int = DEFAULT_COLOR_COUNT): IntArray {
        val targetCount = colorCount.coerceIn(MIN_COLOR_COUNT, MAX_COLOR_COUNT)
        if (source == null || source.isRecycled || source.width <= 0) {
            return fallback(targetCount)
        }

        val sampleWidth = 160
        val sampleHeight = max(1, (source.height * (sampleWidth / source.width.toFloat())).roundToInt())
        val sampled = Bitmap.createScaledBitmap(source, sampleWidth, sampleHeight, true)
        val allPixels = ArrayList<Int>(sampled.width * sampled.height)
        val filteredPixels = ArrayList<Int>(sampled.width * sampled.height)

        for (y in 0 until sampled.height) {
            for (x in 0 until sampled.width) {
                val color = sampled.getPixel(x, y)
                if (Color.alpha(color) < 200) continue
                allPixels += color
                if (isUsefulForClustering(color)) filteredPixels += color
            }
        }

        if (sampled !== source) sampled.recycle()

        val pixels = if (filteredPixels.size >= targetCount * 8) filteredPixels else allPixels
        if (pixels.isEmpty()) return fallback(targetCount)

        val candidates = kMeans(pixels, targetCount)
        val selected = mutableListOf<Int>()
        candidates.forEach { color ->
            if (isFarEnough(color, selected)) {
                selected += color
            }
            if (selected.size == targetCount) return@forEach
        }

        candidates.forEach { color ->
            if (selected.size < targetCount) selected += color
        }

        if (selected.isEmpty()) return fallback(targetCount)
        while (selected.size < targetCount) selected += FALLBACK[selected.size % FALLBACK.size]

        return selected
            .take(targetCount)
            .sortedBy { luminance(it) }
            .toIntArray()
    }

    private fun fallback(colorCount: Int): IntArray {
        val targetCount = colorCount.coerceIn(MIN_COLOR_COUNT, MAX_COLOR_COUNT)
        return IntArray(targetCount) { FALLBACK[it % FALLBACK.size] }
    }

    private fun kMeans(pixels: List<Int>, targetCount: Int): List<Int> {
        val sorted = pixels.sortedBy { luminance(it) }
        val centerCount = targetCount.coerceAtMost(sorted.size)
        val centers = MutableList(centerCount) { index ->
            val position = ((index + 0.5f) * sorted.size / centerCount).toInt().coerceIn(0, sorted.lastIndex)
            Cluster.fromColor(sorted[position])
        }

        repeat(8) {
            val sums = List(centerCount) { ClusterSum() }
            pixels.forEach { color ->
                val nearest = centers.indices.minBy { index -> colorDistance(color, centers[index]) }
                sums[nearest].add(color)
            }
            sums.forEachIndexed { index, sum ->
                if (sum.count > 0) centers[index] = sum.toCluster()
            }
        }

        val counts = IntArray(centerCount)
        pixels.forEach { color ->
            val nearest = centers.indices.minBy { index -> colorDistance(color, centers[index]) }
            counts[nearest]++
        }

        return centers
            .mapIndexed { index, cluster -> cluster.toColor() to score(cluster.toColor(), counts[index]) }
            .sortedByDescending { it.second }
            .map { it.first }
    }

    private fun isUsefulForClustering(color: Int): Boolean {
        val lum = luminance(color)
        val sat = saturation(color)
        return lum in 10f..245f && !(sat < 0.08f && (lum < 32f || lum > 224f))
    }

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

    private fun saturation(color: Int): Float {
        val maxChannel = max(Color.red(color), max(Color.green(color), Color.blue(color))).toFloat()
        val minChannel = minOf(Color.red(color), Color.green(color), Color.blue(color)).toFloat()
        return if (maxChannel <= 0f) 0f else (maxChannel - minChannel) / maxChannel
    }

    private fun score(color: Int, count: Int): Float {
        return count * (1f + saturation(color) * 0.35f)
    }

    private fun colorDistance(color: Int, cluster: Cluster): Float {
        val dr = Color.red(color) - cluster.r
        val dg = Color.green(color) - cluster.g
        val db = Color.blue(color) - cluster.b
        return dr * dr + dg * dg + db * db
    }

    private data class Cluster(
        val r: Float,
        val g: Float,
        val b: Float,
    ) {
        fun toColor(): Int = Color.rgb(r.roundToInt().coerceIn(0, 255), g.roundToInt().coerceIn(0, 255), b.roundToInt().coerceIn(0, 255))

        companion object {
            fun fromColor(color: Int): Cluster {
                return Cluster(Color.red(color).toFloat(), Color.green(color).toFloat(), Color.blue(color).toFloat())
            }
        }
    }

    private class ClusterSum {
        var count: Int = 0
        var r: Long = 0
        var g: Long = 0
        var b: Long = 0

        fun add(color: Int) {
            count++
            r += Color.red(color).toLong()
            g += Color.green(color).toLong()
            b += Color.blue(color).toLong()
        }

        fun toCluster(): Cluster {
            return Cluster(
                r = r / count.toFloat(),
                g = g / count.toFloat(),
                b = b / count.toFloat(),
            )
        }
    }

    const val DEFAULT_COLOR_COUNT = 5
    const val MIN_COLOR_COUNT = 3
    const val MAX_COLOR_COUNT = 9
}
