package com.nile.dynamicisland.service

import android.app.Notification
import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.nile.dynamicisland.DynamicIslandApp
import com.nile.dynamicisland.core.media.IslandArtworkCache
import com.nile.dynamicisland.core.media.MediaControllerBridge
import com.nile.dynamicisland.core.model.ActivityKind
import com.nile.dynamicisland.core.model.ActivitySource
import com.nile.dynamicisland.core.model.IslandActivity
import com.nile.dynamicisland.core.model.IslandSettings
import com.nile.dynamicisland.core.notifications.NotificationActionRegistry
import com.nile.dynamicisland.core.notifications.NotificationClassifier
import com.nile.dynamicisland.core.notifications.NotificationMeta
import com.nile.dynamicisland.core.notifications.StoredNotificationAction
import com.nile.dynamicisland.core.state.IslandStateHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class IslandNotificationListenerService : NotificationListenerService() {

    companion object {
        @Volatile
        var isConnected: Boolean = false
            private set

        private const val LIVE_PREFIX = "notif_"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    private var latestSettings = IslandSettings()

    override fun onListenerConnected() {
        super.onListenerConnected()
        isConnected = true
        val app = application as DynamicIslandApp

        scope.launch {
            app.settingsRepository.settingsFlow.collect { settings ->
                latestSettings = settings
                MediaControllerBridge.updateSettings(settings)
            }
        }

        val comp = ComponentName(this, IslandNotificationListenerService::class.java)
        MediaControllerBridge.attach(this, comp)

        // Scan already-active notifications once on connect
        runCatching {
            activeNotifications?.forEach { processNotification(it) }
        }
    }

    override fun onListenerDisconnected() {
        isConnected = false
        MediaControllerBridge.detach()
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        processNotification(sbn)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val id = "$LIVE_PREFIX${sbn.key}"
        NotificationActionRegistry.remove(id)
        IslandArtworkCache.remove(id)
        IslandStateHolder.removeActivity(id)
    }

    private fun processNotification(sbn: StatusBarNotification) {
        val settings = latestSettings
        if (!settings.enabled) return

        val pkg = sbn.packageName ?: return
        if (!settings.isPackageAllowed(pkg)) return

        val notif = sbn.notification ?: return
        val extras = notif.extras ?: return

        val isGroupSummary = (notif.flags and Notification.FLAG_GROUP_SUMMARY) != 0
        val isOngoing = (notif.flags and Notification.FLAG_ONGOING_EVENT) != 0 || sbn.isOngoing
        val hasMediaToken = extras.containsKey(Notification.EXTRA_MEDIA_SESSION)

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString()?.trim().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()

        val progress = extras.getInt(Notification.EXTRA_PROGRESS, 0)
        val progressMax = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val isIndeterminate = extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)
        val hasProgress = extras.containsKey(Notification.EXTRA_PROGRESS_MAX) && progressMax > 0

        val replyAction = findReplyAction(notif)

        val meta = NotificationMeta(
            packageName = pkg,
            title = title,
            text = text,
            subText = subText,
            category = notif.category,
            isOngoing = isOngoing,
            isGroupSummary = isGroupSummary,
            hasProgress = hasProgress,
            progress = progress,
            progressMax = progressMax,
            isIndeterminate = isIndeterminate,
            hasReplyAction = replyAction != null,
            isMediaNotification = hasMediaToken
        )

        val kind = NotificationClassifier.classify(meta) ?: return
        if (!settings.activityToggles.isAllowed(kind)) return

        val id = "$LIVE_PREFIX${sbn.key}"
        val appLabel = resolveAppLabel(pkg)

        // Store open + quick reply actions safely
        val storedAction = StoredNotificationAction(
            contentIntent = notif.contentIntent,
            replyIntent = replyAction?.actionIntent,
            remoteInputs = replyAction?.remoteInputs,
            primaryInputKey = replyAction?.remoteInputs?.firstOrNull()?.resultKey
        )
        NotificationActionRegistry.put(id, storedAction)

        // Extract large icon (avatar/contact) or small app icon cleanly
        val artwork = extractNotificationBitmap(notif, pkg)
        val artworkVersion = IslandArtworkCache.put(id, artwork, maxSidePx = 128)

        val accent = accentForKind(kind)
        val rightText = NotificationClassifier.extractCompactRightText(kind, meta)
        val progressFraction = NotificationClassifier.extractProgressFraction(meta)

        val activity = IslandActivity(
            id = id,
            kind = kind,
            source = ActivitySource.APP,
            title = title.ifBlank { appLabel },
            subtitle = text.ifBlank { subText },
            accentHex = accent.first,
            secondaryAccentHex = accent.second,
            progress = progressFraction,
            isPlaying = true,
            badgeText = appLabel,
            rightText = rightText,
            packageName = pkg,
            autoDismissMs = if (kind == ActivityKind.MESSAGE && !isOngoing) 6500L else null,
            isSimulated = false,
            canReply = storedAction.canReply,
            artworkVersion = artworkVersion
        )

        // Messages surface cleanly without destroying existing music unless user expands
        IslandStateHolder.upsertLiveActivity(activity)
    }

    private fun findReplyAction(notification: Notification): Notification.Action? {
        val actions = notification.actions ?: return null
        return actions.firstOrNull { action ->
            val inputs = action.remoteInputs
            !inputs.isNullOrEmpty() && inputs.any { it.allowFreeFormInput }
        }
    }

    private fun extractNotificationBitmap(notification: Notification, pkg: String): Bitmap? {
        val largeIcon = notification.getLargeIcon()
        if (largeIcon != null) {
            runCatching {
                val drawable = largeIcon.loadDrawable(this)
                if (drawable != null) return drawableToBitmap(drawable)
            }
        }
        return runCatching {
            val appIcon = packageManager.getApplicationIcon(pkg)
            drawableToBitmap(appIcon)
        }.getOrNull()
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
            return drawable.bitmap
        }
        val w = drawable.intrinsicWidth.coerceIn(48, 128)
        val h = drawable.intrinsicHeight.coerceIn(48, 128)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bmp
    }

    private fun resolveAppLabel(pkg: String): String {
        return runCatching {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() })
    }

    private fun accentForKind(kind: ActivityKind): Pair<Long, Long> = when (kind) {
        ActivityKind.MESSAGE -> 0xFF25D366L to 0xFF60A5FAL
        ActivityKind.DOWNLOAD -> 0xFF60A5FAL to 0xFF818CF8L
        ActivityKind.DELIVERY -> 0xFFFF6B35L to 0xFFFBBF24L
        ActivityKind.RIDE -> 0xFF10B981L to 0xFF38BDF8L
        ActivityKind.SPORTS -> 0xFFEF4444L to 0xFFF8FAFCL
        else -> 0xFF34D399L to 0xFF60A5FAL
    }

    override fun onDestroy() {
        isConnected = false
        MediaControllerBridge.detach()
        NotificationActionRegistry.clear()
        scope.cancel()
        super.onDestroy()
    }
}
