package com.nile.dynamicisland.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.app.SearchManager
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.nile.dynamicisland.DynamicIslandApp
import com.nile.dynamicisland.core.cutout.CutoutDetector
import com.nile.dynamicisland.core.media.MediaControllerBridge
import com.nile.dynamicisland.core.model.CutoutInfo
import com.nile.dynamicisland.core.model.IslandActivity
import com.nile.dynamicisland.core.model.IslandMode
import com.nile.dynamicisland.core.model.IslandSettings
import com.nile.dynamicisland.core.notifications.NotificationActionRegistry
import com.nile.dynamicisland.core.state.IslandLayoutCalculator
import com.nile.dynamicisland.core.state.IslandStateHolder
import com.nile.dynamicisland.overlay.ui.DynamicIslandOverlayContent
import com.nile.dynamicisland.ui.quickreply.QuickReplyActivity
import com.nile.dynamicisland.ui.theme.DynamicIslandTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class IslandAccessibilityService : AccessibilityService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    companion object {
        @Volatile
        var isRunning: Boolean = false
            private set

        @Volatile
        var lastCutoutInfo: CutoutInfo = CutoutInfo()
            private set
    }

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private var windowManager: WindowManager? = null
    private var overlayView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private val cutoutFlow = MutableStateFlow(CutoutInfo())
    private val latestSettings = MutableStateFlow(IslandSettings())
    private var isWindowBleedActive = false

    override fun onCreate() {
        super.onCreate()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        isRunning = true
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        updateCutout()

        val app = application as DynamicIslandApp
        serviceScope.launch {
            app.settingsRepository.settingsFlow.collect { settings ->
                latestSettings.value = settings
                app.haptics.enabled = settings.hapticsEnabled
                applyWindowLayout(includeBleed = true)
            }
        }

        serviceScope.launch {
            combine(
                IslandStateHolder.state,
                latestSettings,
                cutoutFlow
            ) { ui, settings, cutout ->
                Triple(ui, settings, cutout)
            }.collect { (ui, settings, cutout) ->
                val hideForLandscape = settings.autoHideLandscape && cutout.isLandscape
                if (hideForLandscape && !ui.isHiddenByFullscreen) {
                    IslandStateHolder.setHiddenByFullscreen(true)
                } else if (!hideForLandscape && ui.isHiddenByFullscreen && !settings.autoHideFullscreen) {
                    IslandStateHolder.setHiddenByFullscreen(false)
                }
                // Resize window ONCE to the target bounds before animation runs — never every frame!
                applyWindowLayout(includeBleed = true)
            }
        }

        attachOverlay()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    private fun attachOverlay() {
        if (overlayView != null) return

        val app = application as DynamicIslandApp
        val initialCutout = cutoutFlow.value
        val initialGeom = IslandLayoutCalculator.computeGeometry(
            mode = IslandStateHolder.state.value.mode,
            calibration = latestSettings.value.calibration,
            activity = IslandStateHolder.state.value.primaryActivity,
            cutout = initialCutout,
            hasSecondary = IslandStateHolder.state.value.secondaryActivity != null
        )
        val rect = IslandLayoutCalculator.computeWindowRectPx(
            geometry = initialGeom,
            calibration = latestSettings.value.calibration,
            cutout = initialCutout,
            includeAnimationBleed = false
        )

        val params = WindowManager.LayoutParams(
            rect.width,
            rect.height,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = rect.x
            y = rect.y
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            if (latestSettings.value.highRefreshRate) {
                preferredDisplayModeId = CutoutDetector.getPreferredHighRefreshModeId(this@IslandAccessibilityService)
            }
        }

        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@IslandAccessibilityService)
            setViewTreeViewModelStoreOwner(this@IslandAccessibilityService)
            setViewTreeSavedStateRegistryOwner(this@IslandAccessibilityService)
            setContent {
                val uiState by IslandStateHolder.state.collectAsState()
                val settings by latestSettings.collectAsState()
                val cutout by cutoutFlow.collectAsState()
                val geom = IslandLayoutCalculator.computeGeometry(
                    mode = uiState.mode,
                    calibration = settings.calibration,
                    activity = uiState.primaryActivity,
                    cutout = cutout,
                    hasSecondary = uiState.secondaryActivity != null
                )

                DynamicIslandTheme {
                    DynamicIslandOverlayContent(
                        uiState = uiState,
                        settings = settings,
                        geometry = geom,
                        cutout = cutout,
                        onTap = {
                            app.haptics.tap()
                            val primary = uiState.primaryActivity
                            if (primary == null) {
                                IslandStateHolder.showFeedback("اضغط مطولاً أو شغّل نشاط تجريبي")
                            } else if (uiState.mode == IslandMode.EXPANDED) {
                                openActivityApp(primary)
                            } else {
                                openActivityApp(primary)
                            }
                        },
                        onLongPress = {
                            app.haptics.longPress()
                            if (uiState.mode == IslandMode.EXPANDED) {
                                IslandStateHolder.collapse()
                            } else {
                                IslandStateHolder.expand()
                            }
                        },
                        onSwipeUp = {
                            app.haptics.collapse()
                            IslandStateHolder.collapse()
                        },
                        onSwipeDown = {
                            app.haptics.swipeAction()
                            openSearchOrGemini()
                        },
                        onSwipeHorizontal = { delta ->
                            if (uiState.activities.size >= 2) {
                                app.haptics.switchActivity()
                                IslandStateHolder.cycleActivity(delta)
                            }
                        },
                        onTapBubble = {
                            app.haptics.switchActivity()
                            IslandStateHolder.swapWithBubble()
                        },
                        onTogglePlayPause = { id ->
                            app.haptics.tap()
                            if (id == MediaControllerBridge.LIVE_MUSIC_ID) {
                                if (!MediaControllerBridge.togglePlayPause()) {
                                    IslandStateHolder.togglePlayPause(id)
                                }
                            } else {
                                IslandStateHolder.togglePlayPause(id)
                            }
                        },
                        onSkipPrev = { act ->
                            app.haptics.tap()
                            if (act.id == MediaControllerBridge.LIVE_MUSIC_ID) {
                                MediaControllerBridge.skipPrevious()
                            } else {
                                IslandStateHolder.seekTo(act.id, ((act.progress ?: 0f) - 0.1f).coerceAtLeast(0f))
                            }
                        },
                        onSkipNext = { act ->
                            app.haptics.tap()
                            if (act.id == MediaControllerBridge.LIVE_MUSIC_ID) {
                                MediaControllerBridge.skipNext()
                            } else {
                                IslandStateHolder.seekTo(act.id, ((act.progress ?: 0f) + 0.1f).coerceAtMost(1f))
                            }
                        },
                        onSeek = { id, frac ->
                            if (id == MediaControllerBridge.LIVE_MUSIC_ID) {
                                MediaControllerBridge.seekToFraction(frac)
                            }
                            IslandStateHolder.seekTo(id, frac)
                        },
                        onAcceptCall = { id ->
                            app.haptics.tap()
                            IslandStateHolder.acceptCall(id)
                        },
                        onEndCall = { id ->
                            app.haptics.collapse()
                            IslandStateHolder.endOrDeclineCall(id)
                        },
                        onSnoozeAlarm = { id ->
                            app.haptics.tap()
                            IslandStateHolder.snoozeAlarm(id)
                        },
                        onQuickReply = { id, text ->
                            app.haptics.tap()
                            val isReal = uiState.activities.firstOrNull { it.id == id }?.isSimulated == false
                            if (isReal) {
                                val ok = NotificationActionRegistry.sendQuickReply(this@IslandAccessibilityService, id, text)
                                if (ok) {
                                    IslandStateHolder.sendQuickReply(id, text)
                                } else {
                                    IslandStateHolder.showFeedback("تعذّر إرسال الرد عبر التطبيق")
                                }
                            } else {
                                IslandStateHolder.sendQuickReply(id, text)
                            }
                        },
                        onOpenCustomReply = { act ->
                            app.haptics.tap()
                            val replyIntent = Intent(this@IslandAccessibilityService, QuickReplyActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                putExtra(QuickReplyActivity.EXTRA_ACTIVITY_ID, act.id)
                                putExtra(QuickReplyActivity.EXTRA_SENDER, act.title)
                                putExtra(QuickReplyActivity.EXTRA_SIMULATED, act.isSimulated)
                            }
                            IslandStateHolder.collapse()
                            runCatching { startActivity(replyIntent) }
                        },
                        onDismissActivity = { id ->
                            app.haptics.collapse()
                            IslandStateHolder.removeActivity(id)
                        },
                        onOpenApp = { act ->
                            app.haptics.tap()
                            openActivityApp(act)
                        },
                        onAnimationSettled = {
                            if (isWindowBleedActive) {
                                applyWindowLayout(includeBleed = false)
                            }
                        }
                    )
                }
            }
        }

        layoutParams = params
        overlayView = view
        runCatching { windowManager?.addView(view, params) }
    }

    private fun applyWindowLayout(includeBleed: Boolean) {
        val view = overlayView ?: return
        val params = layoutParams ?: return
        val ui = IslandStateHolder.state.value
        val settings = latestSettings.value
        val cutout = cutoutFlow.value

        val geom = IslandLayoutCalculator.computeGeometry(
            mode = ui.mode,
            calibration = settings.calibration,
            activity = ui.primaryActivity,
            cutout = cutout,
            hasSecondary = ui.secondaryActivity != null
        )

        // When collapsing to IDLE/COMPACT, keep bleed briefly during morph; shrink right after settle.
        val rect = IslandLayoutCalculator.computeWindowRectPx(
            geometry = geom,
            calibration = settings.calibration,
            cutout = cutout,
            includeAnimationBleed = includeBleed && ui.mode != IslandMode.IDLE
        )

        val changed = params.x != rect.x ||
            params.y != rect.y ||
            params.width != rect.width ||
            params.height != rect.height

        val shouldShow = settings.enabled && !ui.isHiddenByFullscreen &&
            !(ui.mode == IslandMode.IDLE && !settings.showIdlePill)
        val newFlags = if (shouldShow) {
            params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
        } else {
            params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        val flagsChanged = params.flags != newFlags

        val preferredMode = if (settings.highRefreshRate) {
            CutoutDetector.getPreferredHighRefreshModeId(this)
        } else 0
        val modeChanged = params.preferredDisplayModeId != preferredMode

        if (changed || modeChanged || flagsChanged) {
            params.x = rect.x
            params.y = rect.y
            params.width = rect.width
            params.height = rect.height
            params.flags = newFlags
            params.preferredDisplayModeId = preferredMode
            isWindowBleedActive = includeBleed && ui.mode != IslandMode.IDLE
            runCatching { windowManager?.updateViewLayout(view, params) }
        }
    }

    private fun updateCutout() {
        val detected = CutoutDetector.detect(this)
        lastCutoutInfo = detected
        cutoutFlow.value = detected
    }

    private fun openActivityApp(activity: IslandActivity) {
        if (!activity.isSimulated) {
            if (activity.id == MediaControllerBridge.LIVE_MUSIC_ID && MediaControllerBridge.openSessionApp()) {
                return
            }
            if (NotificationActionRegistry.openContentIntent(activity.id)) {
                return
            }
        }
        val pkg = activity.packageName
        if (!pkg.isNullOrBlank()) {
            val launch = packageManager.getLaunchIntentForPackage(pkg)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (launch != null) {
                runCatching { startActivity(launch) }
                IslandStateHolder.showFeedback("فتح التطبيق: $pkg")
                return
            }
        }
        // Fallback for simulated activities
        IslandStateHolder.showFeedback("محاكاة: فتح ${activity.title}")
    }

    private fun openSearchOrGemini() {
        val candidates = listOf(
            packageManager.getLaunchIntentForPackage("com.google.android.apps.bard"),
            Intent(Intent.ACTION_ASSIST),
            Intent(Intent.ACTION_VOICE_COMMAND),
            Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, "")
        )
        for (intent in candidates) {
            if (intent == null) continue
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent.resolveActivity(packageManager) != null) {
                val started = runCatching { startActivity(intent) }.isSuccess
                if (started) {
                    IslandStateHolder.showFeedback("تم فتح البحث / Gemini")
                    return
                }
            }
        }
        IslandStateHolder.showFeedback("لم يتم العثور على تطبيق بحث أو Gemini")
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateCutout()
        applyWindowLayout(includeBleed = false)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Phase 1: minimal privacy-preserving hook (window state change for landscape/fullscreen prep).
        // Fullscreen game/video package detection expands further in Phase 4.
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        isRunning = false
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        overlayView?.let { runCatching { windowManager?.removeView(it) } }
        overlayView = null
        serviceScope.cancel()
        store.clear()
        super.onDestroy()
    }
}
