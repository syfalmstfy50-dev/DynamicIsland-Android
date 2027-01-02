package com.nile.dynamicisland

import com.nile.dynamicisland.core.model.ActivityKind
import com.nile.dynamicisland.core.model.ActivitySource
import com.nile.dynamicisland.core.model.CalibrationConfig
import com.nile.dynamicisland.core.model.CutoutInfo
import com.nile.dynamicisland.core.model.IslandActivity
import com.nile.dynamicisland.core.model.IslandMode
import com.nile.dynamicisland.core.state.IslandLayoutCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandLayoutCalculatorTest {

    private val hot50iCutout = CutoutInfo(
        detected = true,
        centerXpx = 360,
        topYpx = 18,
        widthPx = 64,
        heightPx = 64,
        rotation = 0,
        screenWidthPx = 720,
        screenHeightPx = 1600,
        density = 2.0f,
        refreshRateHz = 120f
    )

    @Test
    fun enforcesMaxOneSystemAndTwoAppActivities() {
        var list = emptyList<IslandActivity>()
        val music = IslandActivity("m1", ActivityKind.MUSIC, ActivitySource.SYSTEM, "Music")
        val call = IslandActivity("c1", ActivityKind.PHONE_CALL, ActivitySource.SYSTEM, "Call")
        val timer = IslandActivity("t1", ActivityKind.TIMER, ActivitySource.APP, "Timer")
        val delivery = IslandActivity("d1", ActivityKind.DELIVERY, ActivitySource.APP, "Delivery")
        val sports = IslandActivity("s1", ActivityKind.SPORTS, ActivitySource.APP, "Sports")

        list = IslandLayoutCalculator.enforceActivityLimit(list, music)
        list = IslandLayoutCalculator.enforceActivityLimit(list, timer)
        list = IslandLayoutCalculator.enforceActivityLimit(list, delivery)
        assertEquals(3, list.size)

        // Adding a 3rd APP activity evicts oldest APP activity (timer), keeping music + delivery + sports
        list = IslandLayoutCalculator.enforceActivityLimit(list, sports)
        assertEquals(3, list.size)
        assertTrue(list.any { it.id == "m1" })
        assertTrue(list.any { it.id == "d1" })
        assertTrue(list.any { it.id == "s1" })
        assertFalse(list.any { it.id == "t1" })

        // Adding a 2nd SYSTEM activity replaces old SYSTEM activity (music), keeping 2 app activities
        list = IslandLayoutCalculator.enforceActivityLimit(list, call)
        assertEquals(3, list.size)
        assertTrue(list.any { it.id == "c1" })
        assertFalse(list.any { it.id == "m1" })
    }

    @Test
    fun computesTightWindowBoundsAndClampsInsideScreen() {
        val cfg = CalibrationConfig(offsetXdp = 0f, offsetYdp = 0f, widthDp = 104f, heightDp = 32f)
        val idleGeom = IslandLayoutCalculator.computeGeometry(IslandMode.IDLE, cfg, null, hot50iCutout, false)
        val tightRect = IslandLayoutCalculator.computeWindowRectPx(idleGeom, cfg, hot50iCutout, includeAnimationBleed = false)
        assertEquals(208, tightRect.width)
        assertEquals(64, tightRect.height)
        assertEquals(256, tightRect.x)

        // Huge manual offset must still clamp cleanly inside screen
        val farCfg = cfg.copy(offsetXdp = 500f)
        val expandedGeom = IslandLayoutCalculator.computeGeometry(IslandMode.EXPANDED, farCfg, null, hot50iCutout, false)
        val expandedRect = IslandLayoutCalculator.computeWindowRectPx(expandedGeom, farCfg, hot50iCutout, includeAnimationBleed = false)
        assertTrue(expandedRect.x >= 0)
        assertTrue(expandedRect.x + expandedRect.width <= hot50iCutout.screenWidthPx)
        assertTrue(expandedRect.y >= 0)
    }

    @Test
    fun splitModeIncludesBubbleOnlyWhenSecondaryExists() {
        val cfg = CalibrationConfig()
        val act = IslandActivity("m1", ActivityKind.MUSIC, ActivitySource.SYSTEM, "Song")
        val withBubble = IslandLayoutCalculator.computeGeometry(IslandMode.SPLIT, cfg, act, hot50iCutout, hasSecondary = true)
        val withoutBubble = IslandLayoutCalculator.computeGeometry(IslandMode.SPLIT, cfg, act, hot50iCutout, hasSecondary = false)

        assertTrue(withBubble.hasBubble)
        assertFalse(withoutBubble.hasBubble)
        assertTrue(withBubble.totalWidthDp > withoutBubble.totalWidthDp)
    }

    @Test
    fun formatsDurationsWithOptionalHours() {
        assertEquals("00:00", IslandLayoutCalculator.formatDuration(0))
        assertEquals("02:45", IslandLayoutCalculator.formatDuration(165))
        assertEquals("1:01:05", IslandLayoutCalculator.formatDuration(3665))
    }

    @Test
    fun centeredSpecStaysLockedAcrossAllModes() {
        val cfg = CalibrationConfig(offsetXdp = 0f, offsetYdp = 0f, widthDp = 104f, heightDp = 32f)
        val act = IslandActivity("m1", ActivityKind.MUSIC, ActivitySource.SYSTEM, "Song")

        val idle = IslandLayoutCalculator.computeCenteredWindowSpec(
            IslandMode.IDLE,
            IslandLayoutCalculator.computeGeometry(IslandMode.IDLE, cfg, null, hot50iCutout, false),
            cfg,
            hot50iCutout
        )
        val compact = IslandLayoutCalculator.computeCenteredWindowSpec(
            IslandMode.COMPACT,
            IslandLayoutCalculator.computeGeometry(IslandMode.COMPACT, cfg, act, hot50iCutout, false),
            cfg,
            hot50iCutout
        )
        val split = IslandLayoutCalculator.computeCenteredWindowSpec(
            IslandMode.SPLIT,
            IslandLayoutCalculator.computeGeometry(IslandMode.SPLIT, cfg, act, hot50iCutout, true),
            cfg,
            hot50iCutout
        )
        val expanded = IslandLayoutCalculator.computeCenteredWindowSpec(
            IslandMode.EXPANDED,
            IslandLayoutCalculator.computeGeometry(IslandMode.EXPANDED, cfg, act, hot50iCutout, false),
            cfg,
            hot50iCutout
        )

        // All modes must stay symmetrically locked on screen center (offset 0)
        assertEquals(0, idle.xOffsetFromCenterPx)
        assertEquals(0, compact.xOffsetFromCenterPx)
        assertEquals(0, split.xOffsetFromCenterPx)
        assertEquals(0, expanded.xOffsetFromCenterPx)
        assertTrue(expanded.widthPx >= split.widthPx)
        assertTrue(compact.widthPx > idle.widthPx)
    }
}
