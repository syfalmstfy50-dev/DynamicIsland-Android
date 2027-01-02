package com.nile.dynamicisland.core.notifications

import com.nile.dynamicisland.core.model.ActivityKind
import com.nile.dynamicisland.core.model.NavDirection

data class NotificationMeta(
    val packageName: String,
    val title: String,
    val text: String,
    val subText: String = "",
    val category: String? = null,
    val isOngoing: Boolean = false,
    val isGroupSummary: Boolean = false,
    val hasProgress: Boolean = false,
    val progress: Int = 0,
    val progressMax: Int = 0,
    val isIndeterminate: Boolean = false,
    val hasReplyAction: Boolean = false,
    val isMediaNotification: Boolean = false,
    val isCallStyle: Boolean = false,
    val hasAnswerAction: Boolean = false,
    val hasDeclineAction: Boolean = false,
    val hasSnoozeAction: Boolean = false,
    val hasStopAction: Boolean = false,
    val actionLabels: List<String> = emptyList(),
    val usesChronometer: Boolean = false,
    val isCountDownChronometer: Boolean = false,
    val whenTimestampMs: Long = 0L
)

/**
 * Pure Kotlin classifier converting raw Android notification metadata into Dynamic Island kinds.
 * Covers Phase 2 (Music/Messages/Downloads/Delivery/Rides/Sports) and Phase 3
 * (Phone Calls, WhatsApp Calls, Multiple Timers, Stopwatch, Alarms, Google Maps Navigation).
 */
object NotificationClassifier {
    private const val OWN_PACKAGE = "com.nile.dynamicisland"

    private val WHATSAPP_PACKAGES = listOf("com.whatsapp", "com.whatsapp.w4b")
    private val DIALER_PACKAGES = listOf(
        "dialer", "telecom", "incallui", "phone", "call", "truecaller", "contacts"
    )
    private val CLOCK_PACKAGES = listOf("deskclock", "clock", "alarm", "timer", "stopwatch")
    private val NAV_PACKAGES = listOf("apps.maps", "com.waze", "nav", "sygic", "here.app.maps")

    private val DELIVERY_PACKAGES = listOf(
        "talabat", "elmenus", "mrsool", "breadfast", "glovo", "deliveroo",
        "ubereats", "doordash", "hungerstation", "jumia", "noon", "rabbit"
    )
    private val RIDE_PACKAGES = listOf(
        "ubercab", "com.uber", "careem", "indriver", "indrive", "didi",
        "bolt", "lyft", "swvl", "jeeny"
    )
    private val SPORTS_PACKAGES = listOf(
        "sofascore", "fotmob", "flashscore", "365scores", "onefootball",
        "espn", "filgoal", "yallakora", "livescore", "goal.com"
    )
    private val MESSAGING_PACKAGES = listOf(
        "whatsapp", "telegram", "messenger", "com.facebook.orca", "signal",
        "viber", "discord", "instagram", "snapchat", "apps.messaging", "mms", "sms"
    )
    private val DOWNLOAD_PACKAGES = listOf(
        "providers.downloads", "downloadmanager", "com.android.vending"
    )

    private val CALL_KEYWORDS = listOf(
        "incoming call", "ongoing call", "voice call", "video call", "calling", "ringing",
        "مكالمة واردة", "مكالمة جارية", "مكالمة صوتية", "مكالمة فيديو", "يتصل", "يرن"
    )
    private val TIMER_KEYWORDS = listOf("timer", "تايمر", "مؤقت", "المؤقت")
    private val STOPWATCH_KEYWORDS = listOf("stopwatch", "ستوب ووتش", "ساعة إيقاف", "ساعة توقف")
    private val ALARM_KEYWORDS = listOf("alarm", "منبه", "المنبه", "snooze", "غفوة")

    private val DELIVERY_KEYWORDS = listOf(
        "order", "delivery", "courier", "preparing", "on the way", "driver picked",
        "طلب", "طلبك", "دليفري", "توصيل", "تجهيز", "جاري التحضير", "المطعم", "في الطريق إليك"
    )
    private val RIDE_KEYWORDS = listOf(
        "driver", "ride", "pickup", "arriving", "captain", "trip", "heading to",
        "مشوار", "رحلة", "سائق", "كابتن", "هيوصّل", "هيوصل", "قريب منك", "وصل السائق", "في انتظارك"
    )
    private val DOWNLOAD_KEYWORDS = listOf(
        "downloading", "download", "installing", "updating", "mb/", "kb/", "gb/",
        "تحميل", "جاري التحميل", "تنزيل", "جاري التنزيل", "تحديث", "جاري التثبيت"
    )
    private val SPORTS_KEYWORDS = listOf(
        "live", "ht", "ft", "goal", "match", "minute", "half", "vs",
        "مباراة", "مباشر", "الشوط", "الدقيقة", "هدف", "جول", "النتيجة"
    )

    private val SCORE_REGEX = Regex("""\b\d{1,2}\s*[-–:]\s*\d{1,2}\b""")
    private val ETA_MIN_REGEX = Regex("""(\d{1,3})\s*(?:min|mins|minute|د|دقيق|دقائق)""", RegexOption.IGNORE_CASE)
    private val MATCH_MIN_REGEX = Regex("""(\d{1,3})\s*['’′]""")
    private val DISTANCE_REGEX = Regex(
        """(\d+(?:[.,]\d+)?\s*(?:km|m|mi|ft|كم|متر|م))""",
        RegexOption.IGNORE_CASE
    )
    private val CLOCK_TIME_REGEX = Regex("""(\d{1,2}):(\d{2})(?::(\d{2}))?""")

    fun classify(meta: NotificationMeta): ActivityKind? {
        if (meta.packageName == OWN_PACKAGE) return null
        if (meta.isGroupSummary) return null
        if (meta.isMediaNotification) return null
        if (meta.title.isBlank() && meta.text.isBlank()) return null

        val pkg = meta.packageName.lowercase()
        val combined = "${meta.title} ${meta.text} ${meta.subText}".lowercase()
        val isWhatsApp = WHATSAPP_PACKAGES.any { pkg == it || pkg.startsWith("$it.") }

        // 0. Calls (Phone + WhatsApp) — highest real-time priority!
        val looksLikeCall = meta.category == "call" ||
            meta.isCallStyle ||
            ((meta.hasAnswerAction || meta.hasDeclineAction) && !meta.hasReplyAction && (isWhatsApp || DIALER_PACKAGES.any { pkg.contains(it) } || meta.isOngoing)) ||
            (isWhatsApp && meta.isOngoing && CALL_KEYWORDS.any { combined.contains(it) })
        if (looksLikeCall) {
            return if (isWhatsApp) ActivityKind.WHATSAPP_CALL else ActivityKind.PHONE_CALL
        }

        // 1. Navigation (Google Maps / Waze)
        if (meta.category == "navigation" ||
            (NAV_PACKAGES.any { pkg.contains(it) } && (meta.isOngoing || DISTANCE_REGEX.containsMatchIn(combined) || ETA_MIN_REGEX.containsMatchIn(combined)))
        ) {
            return ActivityKind.NAVIGATION
        }

        // 2. Alarms, Timers, Stopwatch
        val isClockApp = CLOCK_PACKAGES.any { pkg.contains(it) }
        if (meta.category == "alarm" ||
            (meta.hasSnoozeAction && (isClockApp || ALARM_KEYWORDS.any { combined.contains(it) }))
        ) {
            return ActivityKind.ALARM
        }
        if (isClockApp || meta.category == "stopwatch") {
            if (STOPWATCH_KEYWORDS.any { combined.contains(it) } || (meta.usesChronometer && !meta.isCountDownChronometer && meta.isOngoing)) {
                return ActivityKind.STOPWATCH
            }
            if (TIMER_KEYWORDS.any { combined.contains(it) } || (meta.isCountDownChronometer && meta.isOngoing)) {
                return ActivityKind.TIMER
            }
            if (ALARM_KEYWORDS.any { combined.contains(it) }) {
                return ActivityKind.ALARM
            }
        }
        if (meta.isCountDownChronometer && meta.isOngoing && TIMER_KEYWORDS.any { combined.contains(it) }) {
            return ActivityKind.TIMER
        }

        // 3. Package-based Ride / Delivery matches
        if (RIDE_PACKAGES.any { pkg.contains(it) && !pkg.contains("eats") } && !meta.hasReplyAction) {
            return ActivityKind.RIDE
        }
        if (DELIVERY_PACKAGES.any { pkg.contains(it) } &&
            (meta.isOngoing || meta.hasProgress || DELIVERY_KEYWORDS.any { combined.contains(it) }) &&
            !meta.hasReplyAction
        ) {
            return ActivityKind.DELIVERY
        }

        // 4. Keyword-based Delivery / Ride fallback (delivery checked first so "طلبك هيوصل" stays DELIVERY)
        if (DELIVERY_KEYWORDS.any { combined.contains(it) } && (meta.isOngoing || meta.hasProgress) && !meta.hasReplyAction) {
            return ActivityKind.DELIVERY
        }
        if (RIDE_KEYWORDS.any { combined.contains(it) } && (meta.isOngoing || meta.hasProgress) && !meta.hasReplyAction) {
            return ActivityKind.RIDE
        }

        // 5. Downloads with real progress bar
        if (meta.hasProgress && meta.progressMax > 0 && !meta.isIndeterminate) {
            if (DOWNLOAD_PACKAGES.any { pkg.contains(it) } ||
                meta.category == "progress" ||
                DOWNLOAD_KEYWORDS.any { combined.contains(it) }
            ) {
                return ActivityKind.DOWNLOAD
            }
        }
        if (DOWNLOAD_PACKAGES.any { pkg.contains(it) } && meta.isOngoing && meta.hasProgress) {
            return ActivityKind.DOWNLOAD
        }

        // 6. Sports live scores
        val hasScorePattern = SCORE_REGEX.containsMatchIn(combined)
        if (SPORTS_PACKAGES.any { pkg.contains(it) } && (hasScorePattern || SPORTS_KEYWORDS.any { combined.contains(it) })) {
            return ActivityKind.SPORTS
        }
        if (hasScorePattern && SPORTS_KEYWORDS.any { combined.contains(it) } && meta.isOngoing) {
            return ActivityKind.SPORTS
        }

        // 7. Messages with quick reply / chat notifications
        if (meta.hasReplyAction || meta.category == "msg") {
            if (!meta.isOngoing) return ActivityKind.MESSAGE
        }
        if (MESSAGING_PACKAGES.any { pkg.contains(it) } && !meta.isOngoing) {
            if (combined.contains("backup") || combined.contains("نسخ احتياطي") || combined.contains("checking for") || combined.contains("missed call")) {
                return null
            }
            return ActivityKind.MESSAGE
        }

        return null
    }

    fun parseNavDirection(text: String): NavDirection {
        val lower = text.lowercase()
        return when {
            lower.contains("u-turn") || lower.contains("uturn") || lower.contains("استدر للخلف") || lower.contains("ارجع") -> NavDirection.UTURN
            lower.contains("arrived") || lower.contains("destination") || lower.contains("وصلت") || lower.contains("الوجهة") -> NavDirection.ARRIVE
            lower.contains("left") || lower.contains("يسار") || lower.contains("شمال") -> NavDirection.LEFT
            lower.contains("right") || lower.contains("يمين") -> NavDirection.RIGHT
            lower.contains("straight") || lower.contains("continue") || lower.contains("head ") || lower.contains("مستقيم") || lower.contains("مباشرة") -> NavDirection.STRAIGHT
            else -> NavDirection.STRAIGHT
        }
    }

    fun extractCompactRightText(kind: ActivityKind, meta: NotificationMeta): String? {
        val combined = "${meta.title} ${meta.text} ${meta.subText}"
        return when (kind) {
            ActivityKind.DOWNLOAD -> {
                if (meta.hasProgress && meta.progressMax > 0) {
                    val pct = ((meta.progress.toFloat() / meta.progressMax.toFloat()) * 100f).toInt().coerceIn(0, 100)
                    "$pct%"
                } else null
            }
            ActivityKind.DELIVERY, ActivityKind.RIDE -> {
                ETA_MIN_REGEX.find(combined)?.groupValues?.getOrNull(1)?.let { "$it د" }
            }
            ActivityKind.NAVIGATION -> {
                DISTANCE_REGEX.find(combined)?.groupValues?.getOrNull(1)?.trim()
                    ?: ETA_MIN_REGEX.find(combined)?.groupValues?.getOrNull(1)?.let { "$it د" }
            }
            ActivityKind.SPORTS -> {
                MATCH_MIN_REGEX.find(combined)?.groupValues?.getOrNull(1)?.let { "$it'" } ?: "LIVE"
            }
            else -> null
        }
    }

    fun extractProgressFraction(meta: NotificationMeta): Float? {
        if (!meta.hasProgress || meta.progressMax <= 0 || meta.isIndeterminate) return null
        return (meta.progress.toFloat() / meta.progressMax.toFloat()).coerceIn(0f, 1f)
    }

    fun extractSecondsFromText(text: String): Long? {
        val match = CLOCK_TIME_REGEX.find(text) ?: return null
        val p1 = match.groupValues[1].toLongOrNull() ?: return null
        val p2 = match.groupValues[2].toLongOrNull() ?: return null
        val p3 = match.groupValues[3].toLongOrNull()
        return if (p3 != null) {
            p1 * 3600L + p2 * 60L + p3
        } else {
            p1 * 60L + p2
        }
    }
}
