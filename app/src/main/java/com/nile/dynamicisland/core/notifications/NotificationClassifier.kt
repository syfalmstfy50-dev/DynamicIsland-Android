package com.nile.dynamicisland.core.notifications

import com.nile.dynamicisland.core.model.ActivityKind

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
    val isMediaNotification: Boolean = false
)

/**
 * Pure Kotlin classifier converting raw Android notification metadata into Dynamic Island kinds.
 * Fully unit-testable without Robolectric or an Android device.
 */
object NotificationClassifier {
    private const val OWN_PACKAGE = "com.nile.dynamicisland"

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
    private val ETA_MIN_REGEX = Regex("""(\d{1,2})\s*(?:min|mins|minute|د|دقيق|دقائق)""", RegexOption.IGNORE_CASE)
    private val MATCH_MIN_REGEX = Regex("""(\d{1,3})\s*['’′]""")

    fun classify(meta: NotificationMeta): ActivityKind? {
        if (meta.packageName == OWN_PACKAGE) return null
        if (meta.isGroupSummary) return null
        if (meta.isMediaNotification) return null // Handled directly by MediaSessionController
        if (meta.title.isBlank() && meta.text.isBlank()) return null

        val pkg = meta.packageName.lowercase()
        val combined = "${meta.title} ${meta.text} ${meta.subText}".lowercase()

        // 1. Package-based matches first (most reliable signal!)
        if (RIDE_PACKAGES.any { pkg.contains(it) && !pkg.contains("eats") } && !meta.hasReplyAction) {
            return ActivityKind.RIDE
        }
        if (DELIVERY_PACKAGES.any { pkg.contains(it) } &&
            (meta.isOngoing || meta.hasProgress || DELIVERY_KEYWORDS.any { combined.contains(it) }) &&
            !meta.hasReplyAction
        ) {
            return ActivityKind.DELIVERY
        }

        // 2. Keyword-based fallback (check delivery before ride so "طلبك هيوصل" stays DELIVERY)
        if (DELIVERY_KEYWORDS.any { combined.contains(it) } && (meta.isOngoing || meta.hasProgress) && !meta.hasReplyAction) {
            return ActivityKind.DELIVERY
        }
        if (RIDE_KEYWORDS.any { combined.contains(it) } && (meta.isOngoing || meta.hasProgress) && !meta.hasReplyAction) {
            return ActivityKind.RIDE
        }

        // 3. Downloads with real progress bar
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

        // 4. Sports live scores
        val hasScorePattern = SCORE_REGEX.containsMatchIn(combined)
        if (SPORTS_PACKAGES.any { pkg.contains(it) } && (hasScorePattern || SPORTS_KEYWORDS.any { combined.contains(it) })) {
            return ActivityKind.SPORTS
        }
        if (hasScorePattern && SPORTS_KEYWORDS.any { combined.contains(it) } && meta.isOngoing) {
            return ActivityKind.SPORTS
        }

        // 5. Messages with quick reply / chat notifications
        if (meta.hasReplyAction || meta.category == "msg") {
            if (!meta.isOngoing) return ActivityKind.MESSAGE
        }
        if (MESSAGING_PACKAGES.any { pkg.contains(it) } && !meta.isOngoing) {
            // Avoid generic backup/sync noise inside WhatsApp/Telegram
            if (combined.contains("backup") || combined.contains("نسخ احتياطي") || combined.contains("checking for")) {
                return null
            }
            return ActivityKind.MESSAGE
        }

        return null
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
}
