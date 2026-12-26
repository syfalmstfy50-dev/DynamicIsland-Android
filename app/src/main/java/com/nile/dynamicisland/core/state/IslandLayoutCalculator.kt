package com.nile.dynamicisland.core.state

import com.nile.dynamicisland.core.model.ActivityKind
import com.nile.dynamicisland.core.model.ActivitySource
import com.nile.dynamicisland.core.model.CalibrationConfig
import com.nile.dynamicisland.core.model.CutoutInfo
import com.nile.dynamicisland.core.model.IslandActivity
import com.nile.dynamicisland.core.model.IslandMode
import kotlin.math.roundToInt

data class IslandGeometry(
    val pillWidthDp: Float,
    val pillHeightDp: Float,
    val cornerRadiusDp: Float,
    val hasBubble: Boolean,
    val bubbleSizeDp: Float,
    val bubbleGapDp: Float,
    val totalWidthDp: Float,
    val totalHeightDp: Float
)

data class WindowRectPx(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int
)

object IslandLayoutCalculator {
    const val MAX_SYSTEM_ACTIVITIES = 1
    const val MAX_APP_ACTIVITIES = 2
    const val MAX_TOTAL_ACTIVITIES = MAX_SYSTEM_ACTIVITIES + MAX_APP_ACTIVITIES

    private const val BUBBLE_GAP_DP = 7f
    private const val BUBBLE_SIZE_DP = 34f
    private const val EXPANDED_MAX_WIDTH_DP = 356f
    private const val SCREEN_HORIZONTAL_MARGIN_DP = 12f
    private const val SAFE_ANIMATION_BLEED_DP = 18f

    fun enforceActivityLimit(
        current: List<IslandActivity>,
        incoming: IslandActivity
    ): List<IslandActivity> {
        val withoutSameId = current.filterNot { it.id == incoming.id }

        if (incoming.source == ActivitySource.EVENT) {
            return withoutSameId
        }

        val systemItems = withoutSameId.filter { it.source == ActivitySource.SYSTEM }.toMutableList()
        val appItems = withoutSameId.filter { it.source == ActivitySource.APP }.toMutableList()

        if (incoming.source == ActivitySource.SYSTEM) {
            while (systemItems.size >= MAX_SYSTEM_ACTIVITIES) {
                systemItems.removeAt(0)
            }
            systemItems.add(incoming)
        } else {
            while (appItems.size >= MAX_APP_ACTIVITIES) {
                appItems.removeAt(0)
            }
            appItems.add(incoming)
        }

        // Put newest/system first so main pill prioritizes active system activities
        return (systemItems + appItems).take(MAX_TOTAL_ACTIVITIES)
    }

    fun computeGeometry(
        mode: IslandMode,
        calibration: CalibrationConfig,
        activity: IslandActivity?,
        cutout: CutoutInfo,
        hasSecondary: Boolean
    ): IslandGeometry {
        val screenWidthDp = (cutout.screenWidthPx / cutout.density).coerceAtLeast(320f)
        val baseWidth = calibration.widthDp.coerceIn(56f, 220f)
        val baseHeight = calibration.heightDp.coerceIn(22f, 52f)

        return when (mode) {
            IslandMode.IDLE -> IslandGeometry(
                pillWidthDp = baseWidth,
                pillHeightDp = baseHeight,
                cornerRadiusDp = baseHeight / 2f,
                hasBubble = false,
                bubbleSizeDp = 0f,
                bubbleGapDp = 0f,
                totalWidthDp = baseWidth,
                totalHeightDp = baseHeight
            )

            IslandMode.COMPACT -> {
                val width = (baseWidth + 96f).coerceIn(176f, (screenWidthDp - 32f).coerceAtMost(246f))
                val height = baseHeight.coerceAtLeast(34f)
                IslandGeometry(
                    pillWidthDp = width,
                    pillHeightDp = height,
                    cornerRadiusDp = height / 2f,
                    hasBubble = false,
                    bubbleSizeDp = 0f,
                    bubbleGapDp = 0f,
                    totalWidthDp = width,
                    totalHeightDp = height
                )
            }

            IslandMode.SPLIT -> {
                val bubbleSize = BUBBLE_SIZE_DP.coerceAtLeast(baseHeight)
                val pillWidth = (baseWidth + 78f).coerceIn(158f, (screenWidthDp - 78f).coerceAtMost(216f))
                val height = baseHeight.coerceAtLeast(34f)
                val showBubble = hasSecondary
                val totalW = if (showBubble) pillWidth + BUBBLE_GAP_DP + bubbleSize else pillWidth
                IslandGeometry(
                    pillWidthDp = pillWidth,
                    pillHeightDp = height,
                    cornerRadiusDp = height / 2f,
                    hasBubble = showBubble,
                    bubbleSizeDp = if (showBubble) bubbleSize else 0f,
                    bubbleGapDp = if (showBubble) BUBBLE_GAP_DP else 0f,
                    totalWidthDp = totalW,
                    totalHeightDp = maxOf(height, bubbleSize)
                )
            }

            IslandMode.EXPANDED -> {
                val width = (screenWidthDp - SCREEN_HORIZONTAL_MARGIN_DP * 2f)
                    .coerceIn(280f, EXPANDED_MAX_WIDTH_DP)
                val height = expandedHeightFor(activity?.kind)
                IslandGeometry(
                    pillWidthDp = width,
                    pillHeightDp = height,
                    cornerRadiusDp = 38f,
                    hasBubble = false,
                    bubbleSizeDp = 0f,
                    bubbleGapDp = 0f,
                    totalWidthDp = width,
                    totalHeightDp = height
                )
            }
        }
    }

    fun expandedHeightFor(kind: ActivityKind?): Float = when (kind) {
        ActivityKind.MUSIC -> 188f
        ActivityKind.PHONE_CALL, ActivityKind.WHATSAPP_CALL -> 166f
        ActivityKind.TIMER, ActivityKind.STOPWATCH, ActivityKind.ALARM -> 150f
        ActivityKind.NAVIGATION -> 154f
        ActivityKind.MESSAGE -> 178f
        ActivityKind.DELIVERY, ActivityKind.RIDE, ActivityKind.DOWNLOAD -> 146f
        ActivityKind.SPORTS -> 148f
        ActivityKind.EARBUDS -> 132f
        ActivityKind.CHARGING, ActivityKind.LOW_BATTERY -> 112f
        else -> 118f
    }

    /**
     * Computes overlay window pixel rect aligned around the camera cutout + user calibration offsets.
     * Adds optional animation bleed only during morph transitions; shrinks to tight bounds afterward.
     */
    fun computeWindowRectPx(
        geometry: IslandGeometry,
        calibration: CalibrationConfig,
        cutout: CutoutInfo,
        includeAnimationBleed: Boolean
    ): WindowRectPx {
        val density = cutout.density.coerceAtLeast(1f)
        val bleedPx = if (includeAnimationBleed) (SAFE_ANIMATION_BLEED_DP * density).roundToInt() else 0

        val contentW = (geometry.totalWidthDp * density).roundToInt()
        val contentH = (geometry.totalHeightDp * density).roundToInt()

        val windowW = (contentW + bleedPx * 2).coerceAtMost(cutout.screenWidthPx)
        val windowH = (contentH + bleedPx * 2).coerceAtMost(cutout.screenHeightPx)

        val anchorCenterX = if (calibration.autoDetectCutout && cutout.detected) {
            cutout.centerXpx
        } else {
            cutout.screenWidthPx / 2
        } + (calibration.offsetXdp * density).roundToInt()

        val baseTopY = if (calibration.autoDetectCutout && cutout.detected) {
            // Center the idle pill vertically around the punch-hole center
            val cutoutCenterY = cutout.topYpx + cutout.heightPx / 2
            val pillHeightPx = (geometry.pillHeightDp * density).roundToInt()
            if (geometry.pillHeightDp > 60f) {
                (cutout.topYpx - (2f * density).roundToInt()).coerceAtLeast((4f * density).roundToInt())
            } else {
                (cutoutCenterY - pillHeightPx / 2).coerceAtLeast((4f * density).roundToInt())
            }
        } else {
            (8f * density).roundToInt()
        }

        val anchorTopY = (baseTopY + (calibration.offsetYdp * density).roundToInt())
            .coerceAtLeast(0)

        val rawX = anchorCenterX - windowW / 2
        val rawY = anchorTopY - (if (geometry.pillHeightDp > 60f) 0 else bleedPx)

        val clampedX = rawX.coerceIn(0, (cutout.screenWidthPx - windowW).coerceAtLeast(0))
        val clampedY = rawY.coerceIn(0, (cutout.screenHeightPx - windowH).coerceAtLeast(0))

        return WindowRectPx(
            x = clampedX,
            y = clampedY,
            width = windowW,
            height = windowH
        )
    }

    fun formatDuration(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return if (hours > 0) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%02d:%02d".format(minutes, seconds)
        }
    }
}
