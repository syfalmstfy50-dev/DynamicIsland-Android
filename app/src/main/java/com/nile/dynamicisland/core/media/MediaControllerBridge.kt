package com.nile.dynamicisland.core.media

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.nile.dynamicisland.core.model.ActivityKind
import com.nile.dynamicisland.core.model.ActivitySource
import com.nile.dynamicisland.core.model.IslandActivity
import com.nile.dynamicisland.core.model.IslandSettings
import com.nile.dynamicisland.core.state.IslandStateHolder

/**
 * Bridges real Android MediaSessionManager sessions into the Dynamic Island.
 */
object MediaControllerBridge {
    const val LIVE_MUSIC_ID = "live_media_session"

    private var sessionManager: MediaSessionManager? = null
    private var activeController: MediaController? = null
    private var listenerComponent: ComponentName? = null
    private var lastArtworkKey: String? = null
    private var lastAccentPair: Pair<Long, Long> = 0xFF22D3EEL to 0xFFA78BFAL
    private var lastArtworkVersion: Int = 0
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var latestSettings: IslandSettings = IslandSettings()

    private val sessionsChangedListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        handleSessionsChanged(controllers.orEmpty())
    }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            pushCurrentMetadata()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            pushCurrentMetadata()
        }

        override fun onSessionDestroyed() {
            detachActiveController()
            IslandArtworkCache.remove(LIVE_MUSIC_ID)
            IslandStateHolder.removeActivity(LIVE_MUSIC_ID)
        }
    }

    fun updateSettings(settings: IslandSettings) {
        val wasAllowed = latestSettings.enabled && latestSettings.activityToggles.musicEnabled
        latestSettings = settings
        val nowAllowed = settings.enabled && settings.activityToggles.musicEnabled
        if (wasAllowed && !nowAllowed) {
            IslandStateHolder.removeActivity(LIVE_MUSIC_ID)
        } else if (nowAllowed && activeController != null) {
            pushCurrentMetadata()
        }
    }

    fun attach(context: Context, component: ComponentName) {
        detach()
        listenerComponent = component
        val mgr = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
        sessionManager = mgr
        runCatching {
            mgr.addOnActiveSessionsChangedListener(sessionsChangedListener, component, mainHandler)
            handleSessionsChanged(mgr.getActiveSessions(component))
        }
    }

    fun detach() {
        runCatching {
            sessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
        }
        detachActiveController()
        sessionManager = null
        listenerComponent = null
    }

    fun refresh() {
        val mgr = sessionManager ?: return
        val comp = listenerComponent ?: return
        runCatching { handleSessionsChanged(mgr.getActiveSessions(comp)) }
    }

    private fun handleSessionsChanged(controllers: List<MediaController>) {
        val settings = latestSettings
        val filtered = controllers.filter { settings.isPackageAllowed(it.packageName) }

        val best = filtered.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: filtered.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_BUFFERING
        } ?: filtered.firstOrNull {
            val st = it.playbackState?.state
            st == PlaybackState.STATE_PAUSED && !it.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).isNullOrBlank()
        }

        if (best == null) {
            detachActiveController()
            IslandStateHolder.removeActivity(LIVE_MUSIC_ID)
            return
        }

        if (activeController?.sessionToken != best.sessionToken) {
            detachActiveController()
            activeController = best
            runCatching { best.registerCallback(controllerCallback, mainHandler) }
            lastArtworkKey = null
        }

        pushCurrentMetadata()
    }

    private fun detachActiveController() {
        activeController?.let {
            runCatching { it.unregisterCallback(controllerCallback) }
        }
        activeController = null
    }

    private fun pushCurrentMetadata() {
        val ctrl = activeController ?: return
        val settings = latestSettings
        if (!settings.enabled || !settings.activityToggles.musicEnabled || !settings.isPackageAllowed(ctrl.packageName)) {
            IslandStateHolder.removeActivity(LIVE_MUSIC_ID)
            return
        }

        val metadata = ctrl.metadata
        val playback = ctrl.playbackState
        val stateCode = playback?.state ?: PlaybackState.STATE_NONE

        if (stateCode == PlaybackState.STATE_STOPPED || stateCode == PlaybackState.STATE_NONE) {
            IslandStateHolder.removeActivity(LIVE_MUSIC_ID)
            return
        }

        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: "موسيقى قيد التشغيل"
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM)
            ?: ctrl.packageName

        val durationMs = (metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L).coerceAtLeast(0L)
        val rawPosMs = playback?.position ?: 0L
        val lastUpdateMs = playback?.lastPositionUpdateTime ?: 0L
        val speed = playback?.playbackSpeed ?: 1f
        val isPlaying = stateCode == PlaybackState.STATE_PLAYING || stateCode == PlaybackState.STATE_BUFFERING

        val estimatedPosMs = if (isPlaying && lastUpdateMs > 0L) {
            val delta = (SystemClock.elapsedRealtime() - lastUpdateMs).coerceAtLeast(0L)
            (rawPosMs + (delta * speed).toLong()).coerceIn(0L, if (durationMs > 0) durationMs else Long.MAX_VALUE)
        } else {
            rawPosMs.coerceAtLeast(0L)
        }

        val artBitmap = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

        val artKey = "${ctrl.packageName}|$title|$artist|${artBitmap?.generationId ?: 0}"
        if (artKey != lastArtworkKey) {
            lastArtworkKey = artKey
            lastArtworkVersion = IslandArtworkCache.put(LIVE_MUSIC_ID, artBitmap, maxSidePx = 144)
            lastAccentPair = IslandArtworkCache.extractAccentColors(artBitmap)
        }

        val progress = if (durationMs > 0L) (estimatedPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else null

        val activity = IslandActivity(
            id = LIVE_MUSIC_ID,
            kind = ActivityKind.MUSIC,
            source = ActivitySource.SYSTEM,
            title = title,
            subtitle = artist,
            accentHex = lastAccentPair.first,
            secondaryAccentHex = lastAccentPair.second,
            progress = progress,
            isPlaying = isPlaying,
            elapsedSeconds = estimatedPosMs / 1000L,
            durationSeconds = durationMs / 1000L,
            badgeText = if (isPlaying) "LIVE" else "PAUSED",
            packageName = ctrl.packageName,
            isSimulated = false,
            artworkVersion = lastArtworkVersion
        )

        IslandStateHolder.upsertLiveActivity(activity)
    }

    fun togglePlayPause(): Boolean {
        val ctrl = activeController ?: return false
        val state = ctrl.playbackState?.state
        return runCatching {
            if (state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING) {
                ctrl.transportControls.pause()
            } else {
                ctrl.transportControls.play()
            }
            true
        }.getOrDefault(false)
    }

    fun skipNext(): Boolean {
        val ctrl = activeController ?: return false
        return runCatching {
            ctrl.transportControls.skipToNext()
            true
        }.getOrDefault(false)
    }

    fun skipPrevious(): Boolean {
        val ctrl = activeController ?: return false
        return runCatching {
            ctrl.transportControls.skipToPrevious()
            true
        }.getOrDefault(false)
    }

    fun seekToFraction(fraction: Float): Boolean {
        val ctrl = activeController ?: return false
        val durationMs = ctrl.metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: return false
        if (durationMs <= 0L) return false
        val targetMs = (durationMs * fraction.coerceIn(0f, 1f)).toLong()
        return runCatching {
            ctrl.transportControls.seekTo(targetMs)
            true
        }.getOrDefault(false)
    }

    fun openSessionApp(): Boolean {
        val pi = activeController?.sessionActivity ?: return false
        return runCatching {
            pi.send()
            true
        }.getOrDefault(false)
    }
}
