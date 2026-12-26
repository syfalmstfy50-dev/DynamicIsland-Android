package com.nile.dynamicisland.core.cutout

import android.content.Context
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.os.Build
import android.util.DisplayMetrics
import android.view.Display
import android.view.WindowManager
import com.nile.dynamicisland.core.model.CutoutInfo

object CutoutDetector {

    fun detect(context: Context): CutoutInfo {
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val display: Display? = displayManager.getDisplay(Display.DEFAULT_DISPLAY)

        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
        val rotation = display?.rotation ?: 0
        val refreshRate = display?.refreshRate ?: 60f

        var screenW = context.resources.displayMetrics.widthPixels
        var screenH = context.resources.displayMetrics.heightPixels
        var cutoutRect: Rect? = null

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val metrics = windowManager.currentWindowMetrics
            screenW = metrics.bounds.width()
            screenH = metrics.bounds.height()
            val insets = metrics.windowInsets
            val cutout = insets.displayCutout
            if (cutout != null) {
                val rects = cutout.boundingRects
                cutoutRect = rects.firstOrNull { !it.isEmpty && it.top <= screenH / 4 }
                    ?: rects.firstOrNull { !it.isEmpty }
            }
        } else {
            val dm = DisplayMetrics()
            @Suppress("DEPRECATION")
            display?.getRealMetrics(dm)
            if (dm.widthPixels > 0 && dm.heightPixels > 0) {
                screenW = dm.widthPixels
                screenH = dm.heightPixels
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val cutout = display?.cutout
                if (cutout != null) {
                    cutoutRect = cutout.boundingRects.firstOrNull { !it.isEmpty }
                }
            }
        }

        return if (cutoutRect != null && cutoutRect.width() > 0 && cutoutRect.height() > 0) {
            CutoutInfo(
                detected = true,
                centerXpx = cutoutRect.centerX(),
                topYpx = cutoutRect.top.coerceAtLeast(0),
                widthPx = cutoutRect.width(),
                heightPx = cutoutRect.height(),
                rotation = rotation,
                screenWidthPx = screenW,
                screenHeightPx = screenH,
                density = density,
                refreshRateHz = refreshRate
            )
        } else {
            val fallbackSize = (28f * density).toInt()
            CutoutInfo(
                detected = false,
                centerXpx = screenW / 2,
                topYpx = (10f * density).toInt(),
                widthPx = fallbackSize,
                heightPx = fallbackSize,
                rotation = rotation,
                screenWidthPx = screenW,
                screenHeightPx = screenH,
                density = density,
                refreshRateHz = refreshRate
            )
        }
    }

    /**
     * Finds the highest refresh-rate display mode ID matching current resolution (e.g., 120Hz on Hot 50i).
     */
    fun getPreferredHighRefreshModeId(context: Context): Int {
        val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val display = displayManager.getDisplay(Display.DEFAULT_DISPLAY) ?: return 0
        val current = display.mode ?: return 0
        val best = display.supportedModes
            .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
            .maxByOrNull { it.refreshRate }
        return best?.modeId ?: 0
    }
}
