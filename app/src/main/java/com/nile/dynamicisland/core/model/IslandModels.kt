package com.nile.dynamicisland.core.model

enum class IslandMode {
    IDLE,
    COMPACT,
    SPLIT,
    EXPANDED
}

enum class ActivitySource {
    SYSTEM, // Music, Navigation, Call (max 1)
    APP,    // Messages, Timers, Delivery, Ride, Download, Sports, etc. (max 2)
    EVENT   // Transient system events (charging, ringer, DND, unlock, etc.)
}

enum class ActivityKind {
    MUSIC,
    PHONE_CALL,
    WHATSAPP_CALL,
    TIMER,
    STOPWATCH,
    ALARM,
    NAVIGATION,
    MESSAGE,
    DELIVERY,
    RIDE,
    DOWNLOAD,
    SPORTS,
    CHARGING,
    LOW_BATTERY,
    RINGER_MODE,
    DND,
    EARBUDS,
    SCREEN_RECORD,
    HOTSPOT,
    FLASHLIGHT,
    PRIVACY_MIC,
    PRIVACY_CAM,
    UNLOCK
}

enum class NavDirection {
    STRAIGHT,
    LEFT,
    RIGHT,
    UTURN,
    ARRIVE
}

enum class AppFilterMode(val labelAr: String) {
    ALL_EXCEPT_BLOCKED("الكل ماعدا المقفول"),
    ONLY_SELECTED("التطبيقات المختارة فقط")
}

enum class AnimationPreset(
    val displayNameAr: String,
    val subtitleAr: String,
    val dampingRatio: Float,
    val stiffness: Float
) {
    FLUID(
        displayNameAr = "انسيابي (Fluid)",
        subtitleAr = "حركة ناعمة قريبة من iOS",
        dampingRatio = 0.72f,
        stiffness = 380f
    ),
    BOUNCY(
        displayNameAr = "مرن (Bouncy)",
        subtitleAr = "ارتداد واضح وحركة حيوية",
        dampingRatio = 0.56f,
        stiffness = 310f
    ),
    SNAPPY(
        displayNameAr = "سريع (Snappy)",
        subtitleAr = "استجابة فورية بدون ارتداد",
        dampingRatio = 0.88f,
        stiffness = 620f
    )
}

data class IslandActivity(
    val id: String,
    val kind: ActivityKind,
    val source: ActivitySource,
    val title: String,
    val subtitle: String = "",
    val accentHex: Long = 0xFF34D399,
    val secondaryAccentHex: Long = 0xFF60A5FA,
    val progress: Float? = null,
    val isPlaying: Boolean = true,
    val elapsedSeconds: Long = 0L,
    val remainingSeconds: Long = 0L,
    val durationSeconds: Long = 0L,
    val isIncoming: Boolean = false,
    val isCallActive: Boolean = false,
    val badgeText: String? = null,
    val metaText: String? = null,
    val rightText: String? = null,
    val packageName: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val autoDismissMs: Long? = null,
    val privacyMic: Boolean = false,
    val privacyCam: Boolean = false,
    val quickReplyText: String? = null,
    val isSimulated: Boolean = true,
    val canReply: Boolean = false,
    val artworkVersion: Int = 0,
    val navDirection: NavDirection = NavDirection.RIGHT,
    val hasAnswerAction: Boolean = false,
    val hasDeclineAction: Boolean = false,
    val hasSnoozeAction: Boolean = false,
    val hasStopAction: Boolean = false,
    val hasToggleAction: Boolean = false,
    val isFinished: Boolean = false
)

data class CalibrationConfig(
    val offsetXdp: Float = 0f,
    val offsetYdp: Float = 0f,
    val widthDp: Float = 104f,
    val heightDp: Float = 32f,
    val autoDetectCutout: Boolean = true
)

data class ActivityToggles(
    val musicEnabled: Boolean = true,
    val messagesEnabled: Boolean = true,
    val downloadsEnabled: Boolean = true,
    val deliveryEnabled: Boolean = true,
    val rideEnabled: Boolean = true,
    val sportsEnabled: Boolean = true,
    val callsEnabled: Boolean = true,
    val timersEnabled: Boolean = true,
    val navigationEnabled: Boolean = true
) {
    fun isAllowed(kind: ActivityKind): Boolean = when (kind) {
        ActivityKind.MUSIC -> musicEnabled
        ActivityKind.MESSAGE -> messagesEnabled
        ActivityKind.DOWNLOAD -> downloadsEnabled
        ActivityKind.DELIVERY -> deliveryEnabled
        ActivityKind.RIDE -> rideEnabled
        ActivityKind.SPORTS -> sportsEnabled
        ActivityKind.PHONE_CALL, ActivityKind.WHATSAPP_CALL -> callsEnabled
        ActivityKind.TIMER, ActivityKind.STOPWATCH, ActivityKind.ALARM -> timersEnabled
        ActivityKind.NAVIGATION -> navigationEnabled
        else -> true
    }
}

data class IslandSettings(
    val enabled: Boolean = true,
    val calibration: CalibrationConfig = CalibrationConfig(),
    val animationPreset: AnimationPreset = AnimationPreset.FLUID,
    val gooeyEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val autoHideFullscreen: Boolean = true,
    val autoHideLandscape: Boolean = false,
    val showIdlePill: Boolean = true,
    val highRefreshRate: Boolean = true,
    val privacyDotEnabled: Boolean = true,
    val activityToggles: ActivityToggles = ActivityToggles(),
    val appFilterMode: AppFilterMode = AppFilterMode.ALL_EXCEPT_BLOCKED,
    val selectedPackages: Set<String> = emptySet(),
    val blockedPackages: Set<String> = emptySet()
) {
    fun isPackageAllowed(packageName: String?): Boolean {
        if (packageName.isNullOrBlank()) return true
        return when (appFilterMode) {
            AppFilterMode.ALL_EXCEPT_BLOCKED -> packageName !in blockedPackages
            AppFilterMode.ONLY_SELECTED -> selectedPackages.isEmpty() || packageName in selectedPackages
        }
    }
}

data class CutoutInfo(
    val detected: Boolean = false,
    val centerXpx: Int = 360,
    val topYpx: Int = 18,
    val widthPx: Int = 72,
    val heightPx: Int = 72,
    val rotation: Int = 0,
    val screenWidthPx: Int = 720,
    val screenHeightPx: Int = 1600,
    val density: Float = 2f,
    val refreshRateHz: Float = 120f
) {
    val isLandscape: Boolean
        get() = screenWidthPx > screenHeightPx
}

data class IslandUiState(
    val mode: IslandMode = IslandMode.IDLE,
    val activities: List<IslandActivity> = emptyList(),
    val activeIndex: Int = 0,
    val transientEvent: IslandActivity? = null,
    val isHiddenByFullscreen: Boolean = false,
    val lastGestureFeedback: String? = null,
    val lastQuickReplySent: String? = null,
    val unlockPulseId: Int = 0
) {
    val primaryActivity: IslandActivity?
        get() = transientEvent ?: activities.getOrNull(activeIndex.coerceIn(0, (activities.size - 1).coerceAtLeast(0)))

    val secondaryActivity: IslandActivity?
        get() {
            if (transientEvent != null) return activities.firstOrNull()
            if (activities.size < 2) return null
            val idx = (activeIndex + 1) % activities.size
            return activities.getOrNull(idx)
        }

    val totalActivities: Int
        get() = activities.size
}
