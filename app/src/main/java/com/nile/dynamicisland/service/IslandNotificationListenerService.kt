package com.nile.dynamicisland.service

import android.app.Notification
import android.app.Person
import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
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

        private val ANSWER_WORDS = listOf("answer", "accept", "pick up", "رد", "قبول", "إجابة")
        private val DECLINE_WORDS = listOf("decline", "reject", "hang up", "end call", "end", "dismiss", "رفض", "إنهاء", "إغلاق")
        private val SNOOZE_WORDS = listOf("snooze", "غفوة")
        private val STOP_WORDS = listOf("stop", "dismiss", "delete", "reset", "cancel", "إيقاف", "إغلاق", "حذف", "إلغاء")
        private val TOGGLE_WORDS = listOf("pause", "resume", "play", "start", "إيقاف مؤقت", "استئناف", "تشغيل", "متابعة")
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
        val template = extras.getString(Notification.EXTRA_TEMPLATE).orEmpty()
        val isCallStyle = template.contains("CallStyle", ignoreCase = true)

        var title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        if (title.isBlank() && isCallStyle && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val person = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                extras.getParcelable(Notification.EXTRA_CALL_PERSON, Person::class.java)
            } else {
                @Suppress("DEPRECATION")
                extras.getParcelable(Notification.EXTRA_CALL_PERSON)
            }
            title = person?.name?.toString()?.trim().orEmpty()
        }

        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString()?.trim().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()

        val progress = extras.getInt(Notification.EXTRA_PROGRESS, 0)
        val progressMax = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val isIndeterminate = extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)
        val hasProgress = extras.containsKey(Notification.EXTRA_PROGRESS_MAX) && progressMax > 0

        val replyAction = findReplyAction(notif)
        val answerAction = findActionByKeywords(notif, ANSWER_WORDS)
        val declineAction = findActionByKeywords(notif, DECLINE_WORDS)
        val snoozeAction = findActionByKeywords(notif, SNOOZE_WORDS)
        val stopAction = findActionByKeywords(notif, STOP_WORDS)
        val toggleAction = findActionByKeywords(notif, TOGGLE_WORDS)

        val usesChronometer = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false)
        val isCountDown = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN, false)
        } else false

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
            isMediaNotification = hasMediaToken,
            isCallStyle = isCallStyle,
            hasAnswerAction = answerAction != null,
            hasDeclineAction = declineAction != null,
            hasSnoozeAction = snoozeAction != null,
            hasStopAction = stopAction != null,
            actionLabels = notif.actions?.mapNotNull { it.title?.toString() }.orEmpty(),
            usesChronometer = usesChronometer,
            isCountDownChronometer = isCountDown,
            whenTimestampMs = notif.`when`
        )

        val kind = NotificationClassifier.classify(meta) ?: return
        if (!settings.activityToggles.isAllowed(kind)) return

        val id = "$LIVE_PREFIX${sbn.key}"
        val appLabel = resolveAppLabel(pkg)

        val storedAction = StoredNotificationAction(
            contentIntent = notif.contentIntent,
            replyIntent = replyAction?.actionIntent,
            remoteInputs = replyAction?.remoteInputs,
            primaryInputKey = replyAction?.remoteInputs?.firstOrNull()?.resultKey,
            answerIntent = answerAction?.actionIntent,
            declineIntent = declineAction?.actionIntent,
            snoozeIntent = snoozeAction?.actionIntent,
            stopIntent = stopAction?.actionIntent,
            toggleIntent = toggleAction?.actionIntent
        )
        NotificationActionRegistry.put(id, storedAction)

        val artwork = extractNotificationBitmap(notif, pkg)
        val artworkVersion = IslandArtworkCache.put(id, artwork, maxSidePx = 128)

        val accent = accentForKind(kind)
        val rightText = NotificationClassifier.extractCompactRightText(kind, meta)
        val progressFraction = NotificationClassifier.extractProgressFraction(meta)
        val nowMs = System.currentTimeMillis()

        val source = when (kind) {
            ActivityKind.PHONE_CALL, ActivityKind.WHATSAPP_CALL, ActivityKind.NAVIGATION -> ActivitySource.SYSTEM
            else -> ActivitySource.APP
        }

        val isIncomingCall = if (kind == ActivityKind.PHONE_CALL || kind == ActivityKind.WHATSAPP_CALL) {
            val callType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                extras.getInt(Notification.EXTRA_CALL_TYPE, 0)
            } else 0
            callType == 1 || answerAction != null
        } else false

        val isActiveCall = (kind == ActivityKind.PHONE_CALL || kind == ActivityKind.WHATSAPP_CALL) && !isIncomingCall

        val elapsedSec = when {
            isActiveCall && notif.`when` in 1L..nowMs -> (nowMs - notif.`when`) / 1000L
            kind == ActivityKind.STOPWATCH && notif.`when` in 1L..nowMs -> (nowMs - notif.`when`) / 1000L
            kind == ActivityKind.STOPWATCH -> NotificationClassifier.extractSecondsFromText("$title $text") ?: 0L
            else -> 0L
        }

        val remainingSec = when {
            kind == ActivityKind.TIMER && isCountDown && notif.`when` > nowMs -> (notif.`when` - nowMs) / 1000L
            kind == ActivityKind.TIMER -> NotificationClassifier.extractSecondsFromText("$title $text") ?: 0L
            else -> 0L
        }

        val isPausedClock = (kind == ActivityKind.TIMER || kind == ActivityKind.STOPWATCH) &&
            (text.contains("paused", ignoreCase = true) || text.contains("مؤقتاً") || text.contains("متوقف"))

        val navDir = if (kind == ActivityKind.NAVIGATION) {
            NotificationClassifier.parseNavDirection("$title $text $subText")
        } else com.nile.dynamicisland.core.model.NavDirection.RIGHT

        val activity = IslandActivity(
            id = id,
            kind = kind,
            source = source,
            title = title.ifBlank { appLabel },
            subtitle = text.ifBlank { subText },
            accentHex = accent.first,
            secondaryAccentHex = accent.second,
            progress = progressFraction,
            isPlaying = !isPausedClock,
            elapsedSeconds = elapsedSec.coerceAtLeast(0L),
            remainingSeconds = remainingSec.coerceAtLeast(0L),
            durationSeconds = if (kind == ActivityKind.TIMER) remainingSec.coerceAtLeast(1L) else 0L,
            isIncoming = isIncomingCall || kind == ActivityKind.ALARM,
            isCallActive = isActiveCall,
            badgeText = if (kind == ActivityKind.WHATSAPP_CALL) "WA" else appLabel,
            metaText = if (kind == ActivityKind.NAVIGATION) subText.ifBlank { appLabel } else null,
            rightText = rightText,
            packageName = pkg,
            autoDismissMs = if (kind == ActivityKind.MESSAGE && !isOngoing) 6500L else null,
            isSimulated = false,
            canReply = storedAction.canReply,
            artworkVersion = artworkVersion,
            navDirection = navDir,
            hasAnswerAction = answerAction != null,
            hasDeclineAction = declineAction != null,
            hasSnoozeAction = snoozeAction != null,
            hasStopAction = stopAction != null,
            hasToggleAction = toggleAction != null
        )

        val expandUrgent = (isIncomingCall || kind == ActivityKind.ALARM)
        IslandStateHolder.upsertLiveActivity(activity, expandIfUrgent = expandUrgent)
    }

    private fun findReplyAction(notification: Notification): Notification.Action? {
        val actions = notification.actions ?: return null
        return actions.firstOrNull { action ->
            val inputs = action.remoteInputs
            !inputs.isNullOrEmpty() && inputs.any { it.allowFreeFormInput }
        }
    }

    private fun findActionByKeywords(notification: Notification, keywords: List<String>): Notification.Action? {
        val actions = notification.actions ?: return null
        return actions.firstOrNull { action ->
            val label = action.title?.toString()?.lowercase().orEmpty()
            label.isNotBlank() && keywords.any { label.contains(it) }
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
        // Bug fix: return a safe owned copy instead of referencing an external bitmap that might be recycled
        if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
            val copy = drawable.bitmap.copy(Bitmap.Config.ARGB_8888, false)
            if (copy != null) return copy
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
        ActivityKind.PHONE_CALL -> 0xFF34D399L to 0xFFEF4444L
        ActivityKind.WHATSAPP_CALL -> 0xFF25D366L to 0xFFEF4444L
        ActivityKind.NAVIGATION -> 0xFF38BDF8L to 0xFF34D399L
        ActivityKind.TIMER -> 0xFFFB923CL to 0xFFFACC15L
        ActivityKind.STOPWATCH -> 0xFFFBBF24L to 0xFFF59E0BL
        ActivityKind.ALARM -> 0xFFF43F5EL to 0xFFFB923CL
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
