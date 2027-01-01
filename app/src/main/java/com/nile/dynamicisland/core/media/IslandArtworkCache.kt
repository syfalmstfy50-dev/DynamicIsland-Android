package com.nile.dynamicisland.core.media

import android.graphics.Bitmap
import android.graphics.Color
import android.util.LruCache
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.max
import kotlin.math.min

/**
 * Lightweight bounded in-memory artwork cache so IslandActivity stays immutable and tiny.
 */
object IslandArtworkCache {
    private val cache = object : LruCache<String, Bitmap>(16) {}
    private val versionCounter = AtomicInteger(1)

    fun put(id: String, bitmap: Bitmap?, maxSidePx: Int = 144): Int {
        if (bitmap == null || bitmap.isRecycled) {
            cache.remove(id)
            return versionCounter.incrementAndGet()
        }
        val scaled = scaleDownIfNeeded(bitmap, maxSidePx)
        cache.put(id, scaled)
        return versionCounter.incrementAndGet()
    }

    fun get(id: String): Bitmap? {
        val bmp = cache.get(id) ?: return null
        return if (bmp.isRecycled) {
            cache.remove(id)
            null
        } else bmp
    }

    fun remove(id: String) {
        cache.remove(id)
    }

    fun clear() {
        cache.evictAll()
    }

    private fun scaleDownIfNeeded(source: Bitmap, maxSidePx: Int): Bitmap {
        val w = source.width
        val h = source.height
        if (w <= 0 || h <= 0) return source
        if (max(w, h) <= maxSidePx) return source
        val scale = maxSidePx.toFloat() / max(w, h).toFloat()
        val newW = (w * scale).toInt().coerceAtLeast(1)
        val newH = (h * scale).toInt().coerceAtLeast(1)
        return runCatching { Bitmap.createScaledBitmap(source, newW, newH, true) }.getOrDefault(source)
    }

    /**
     * Fast dominant vibrant-pair color extractor (zero extra dependency) for dynamic waveform colors.
     */
    fun extractAccentColors(bitmap: Bitmap?): Pair<Long, Long> {
        val fallback = 0xFF22D3EEL to 0xFFA78BFAL
        if (bitmap == null || bitmap.isRecycled) return fallback

        val tiny = runCatching { Bitmap.createScaledBitmap(bitmap, 12, 12, true) }.getOrNull()
            ?: return fallback

        val hsv = FloatArray(3)
        var bestScore = -1f
        var bestColor = 0xFF22D3EE.toInt()
        var secondScore = -1f
        var secondColor = 0xFFA78BFA.toInt()

        for (y in 0 until tiny.height) {
            for (x in 0 until tiny.width) {
                val pixel = tiny.getPixel(x, y)
                if (Color.alpha(pixel) < 120) continue
                Color.colorToHSV(pixel, hsv)
                val sat = hsv[1]
                val valB = hsv[2]
                // Favor vivid, readable colors on pure black backgrounds
                val score = sat * 0.7f + valB * 0.3f
                if (valB < 0.25f) continue
                if (score > bestScore) {
                    if (hueDistance(bestColor, pixel) > 28f) {
                        secondScore = bestScore
                        secondColor = bestColor
                    }
                    bestScore = score
                    bestColor = pixel
                } else if (score > secondScore && hueDistance(bestColor, pixel) > 28f) {
                    secondScore = score
                    secondColor = pixel
                }
            }
        }

        if (bestScore < 0.28f) return fallback
        val primary = brightenForBlackBg(bestColor)
        val secondary = if (secondScore > 0.25f) brightenForBlackBg(secondColor) else shiftHue(primary, 42f)
        return primary to secondary
    }

    private fun hueDistance(c1: Int, c2: Int): Float {
        val h1 = FloatArray(3)
        val h2 = FloatArray(3)
        Color.colorToHSV(c1, h1)
        Color.colorToHSV(c2, h2)
        val diff = kotlin.math.abs(h1[0] - h2[0])
        return min(diff, 360f - diff)
    }

    private fun brightenForBlackBg(color: Int): Long {
        val hsv = FloatArray(3)
        Color.colorToHSV(color, hsv)
        hsv[1] = hsv[1].coerceIn(0.45f, 0.92f)
        hsv[2] = hsv[2].coerceIn(0.72f, 0.98f)
        return (Color.HSVToColor(hsv).toLong() and 0xFFFFFFFFL)
    }

    private fun shiftHue(argb: Long, delta: Float): Long {
        val hsv = FloatArray(3)
        Color.colorToHSV(argb.toInt(), hsv)
        hsv[0] = (hsv[0] + delta) % 360f
        return (Color.HSVToColor(hsv).toLong() and 0xFFFFFFFFL)
    }
}
