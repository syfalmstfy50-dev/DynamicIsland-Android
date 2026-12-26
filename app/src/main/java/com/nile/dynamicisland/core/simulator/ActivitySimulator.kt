package com.nile.dynamicisland.core.simulator

import com.nile.dynamicisland.core.model.ActivityKind
import com.nile.dynamicisland.core.model.ActivitySource
import com.nile.dynamicisland.core.model.IslandActivity

object ActivitySimulator {

    fun music(): IslandActivity = IslandActivity(
        id = "sim_music",
        kind = ActivityKind.MUSIC,
        source = ActivitySource.SYSTEM,
        title = "Tamally Ma'ak",
        subtitle = "Amr Diab • Cairo Nights",
        accentHex = 0xFF22D3EE,
        secondaryAccentHex = 0xFFA78BFA,
        progress = 0.42f,
        isPlaying = true,
        elapsedSeconds = 112L,
        durationSeconds = 268L,
        badgeText = "LIVE",
        packageName = "com.spotify.music"
    )

    fun phoneCall(incoming: Boolean = true): IslandActivity = IslandActivity(
        id = "sim_call",
        kind = ActivityKind.PHONE_CALL,
        source = ActivitySource.SYSTEM,
        title = "أحمد محمود",
        subtitle = if (incoming) "مكالمة واردة..." else "متصل",
        accentHex = 0xFF34D399,
        secondaryAccentHex = 0xFFEF4444,
        isIncoming = incoming,
        isCallActive = !incoming,
        elapsedSeconds = if (incoming) 0L else 48L,
        badgeText = "Phone"
    )

    fun whatsappCall(incoming: Boolean = true): IslandActivity = IslandActivity(
        id = "sim_wa_call",
        kind = ActivityKind.WHATSAPP_CALL,
        source = ActivitySource.SYSTEM,
        title = "سارة علي",
        subtitle = if (incoming) "مكالمة واتساب واردة..." else "واتساب • متصل",
        accentHex = 0xFF25D366,
        secondaryAccentHex = 0xFFEF4444,
        isIncoming = incoming,
        isCallActive = !incoming,
        elapsedSeconds = if (incoming) 0L else 75L,
        badgeText = "WA",
        packageName = "com.whatsapp"
    )

    fun timer(): IslandActivity = IslandActivity(
        id = "sim_timer",
        kind = ActivityKind.TIMER,
        source = ActivitySource.APP,
        title = "تايمر القهوة",
        subtitle = "متبقي",
        accentHex = 0xFFFB923C,
        secondaryAccentHex = 0xFFFACC15,
        remainingSeconds = 165L,
        durationSeconds = 300L,
        progress = 0.45f,
        isPlaying = true
    )

    fun stopwatch(): IslandActivity = IslandActivity(
        id = "sim_stopwatch",
        kind = ActivityKind.STOPWATCH,
        source = ActivitySource.APP,
        title = "ستوب ووتش",
        subtitle = "شغّال",
        accentHex = 0xFFFBBF24,
        secondaryAccentHex = 0xFFF59E0B,
        elapsedSeconds = 84L,
        isPlaying = true
    )

    fun alarm(): IslandActivity = IslandActivity(
        id = "sim_alarm",
        kind = ActivityKind.ALARM,
        source = ActivitySource.APP,
        title = "منبه الفجر",
        subtitle = "05:15 ص",
        accentHex = 0xFFF43F5E,
        secondaryAccentHex = 0xFFFB923C,
        isIncoming = true,
        badgeText = "ALARM"
    )

    fun navigation(): IslandActivity = IslandActivity(
        id = "sim_nav",
        kind = ActivityKind.NAVIGATION,
        source = ActivitySource.SYSTEM,
        title = "انعطف يميناً بعد 250 م",
        subtitle = "شارع التسعين • الوصول 14 د",
        accentHex = 0xFF38BDF8,
        secondaryAccentHex = 0xFF34D399,
        progress = 0.62f,
        rightText = "250م",
        metaText = "ETA 9:36",
        packageName = "com.google.android.apps.maps"
    )

    fun message(): IslandActivity = IslandActivity(
        id = "sim_msg",
        kind = ActivityKind.MESSAGE,
        source = ActivitySource.APP,
        title = "محمد حسن",
        subtitle = "انت فين دلوقتي؟ مستنيك عند الكافيه ☕",
        accentHex = 0xFF25D366,
        secondaryAccentHex = 0xFF60A5FA,
        badgeText = "WhatsApp",
        packageName = "com.whatsapp",
        quickReplyText = "في الطريق! 5 دقايق"
    )

    fun delivery(): IslandActivity = IslandActivity(
        id = "sim_delivery",
        kind = ActivityKind.DELIVERY,
        source = ActivitySource.APP,
        title = "طلبك في الطريق",
        subtitle = "الكابتن على بُعد 6 دقائق",
        accentHex = 0xFFFF6B35,
        secondaryAccentHex = 0xFFFBBF24,
        progress = 0.72f,
        rightText = "6 د",
        badgeText = "Talabat"
    )

    fun ride(): IslandActivity = IslandActivity(
        id = "sim_ride",
        kind = ActivityKind.RIDE,
        source = ActivitySource.APP,
        title = "كريم — هيوصل خلال 3 د",
        subtitle = "هيونداي أكسنت • س ج ب 482",
        accentHex = 0xFF10B981,
        secondaryAccentHex = 0xFF38BDF8,
        progress = 0.80f,
        rightText = "3 د",
        badgeText = "Ride"
    )

    fun download(): IslandActivity = IslandActivity(
        id = "sim_download",
        kind = ActivityKind.DOWNLOAD,
        source = ActivitySource.APP,
        title = "تحديث النظام.apk",
        subtitle = "42.5 MB / 62.0 MB",
        accentHex = 0xFF60A5FA,
        secondaryAccentHex = 0xFF818CF8,
        progress = 0.68f,
        rightText = "68%"
    )

    fun sports(): IslandActivity = IslandActivity(
        id = "sim_sports",
        kind = ActivityKind.SPORTS,
        source = ActivitySource.APP,
        title = "الأهلي 2 - 1 الزمالك",
        subtitle = "الشوط الثاني • الدقيقة 78'",
        accentHex = 0xFFEF4444,
        secondaryAccentHex = 0xFFF8FAFC,
        progress = 0.86f,
        rightText = "78'",
        badgeText = "LIVE"
    )

    fun charging(): IslandActivity = IslandActivity(
        id = "ev_charging",
        kind = ActivityKind.CHARGING,
        source = ActivitySource.EVENT,
        title = "جاري الشحن",
        subtitle = "شحن سريع 18W",
        accentHex = 0xFF34D399,
        progress = 0.78f,
        rightText = "78%",
        autoDismissMs = 3600L
    )

    fun lowBattery(): IslandActivity = IslandActivity(
        id = "ev_low_bat",
        kind = ActivityKind.LOW_BATTERY,
        source = ActivitySource.EVENT,
        title = "البطارية منخفضة",
        subtitle = "شغّل وضع توفير الطاقة",
        accentHex = 0xFFEF4444,
        progress = 0.14f,
        rightText = "14%",
        autoDismissMs = 4000L
    )

    fun ringerMode(silent: Boolean = true): IslandActivity = IslandActivity(
        id = "ev_ringer",
        kind = ActivityKind.RINGER_MODE,
        source = ActivitySource.EVENT,
        title = if (silent) "الوضع الصامت" else "وضع الاهتزاز",
        subtitle = if (silent) "تم كتم الصوت" else "اهتزاز فقط",
        accentHex = if (silent) 0xFFF43F5E else 0xFFFBBF24,
        rightText = if (silent) "صامت" else "اهتزاز",
        autoDismissMs = 2800L
    )

    fun dnd(): IslandActivity = IslandActivity(
        id = "ev_dnd",
        kind = ActivityKind.DND,
        source = ActivitySource.EVENT,
        title = "عدم الإزعاج",
        subtitle = "الإشعارات مكتومة مؤقتاً",
        accentHex = 0xFF8B5CF6,
        rightText = "ON",
        autoDismissMs = 3000L
    )

    fun earbuds(): IslandActivity = IslandActivity(
        id = "ev_earbuds",
        kind = ActivityKind.EARBUDS,
        source = ActivitySource.EVENT,
        title = "سماعة البلوتوث متصلة",
        subtitle = "L 92% • R 88% • العلبة 64%",
        accentHex = 0xFF38BDF8,
        progress = 0.90f,
        rightText = "90%",
        autoDismissMs = 4000L
    )

    fun screenRecord(): IslandActivity = IslandActivity(
        id = "ev_screenrec",
        kind = ActivityKind.SCREEN_RECORD,
        source = ActivitySource.APP,
        title = "تسجيل الشاشة",
        subtitle = "جاري التسجيل...",
        accentHex = 0xFFEF4444,
        elapsedSeconds = 12L,
        isPlaying = true
    )

    fun hotspot(): IslandActivity = IslandActivity(
        id = "ev_hotspot",
        kind = ActivityKind.HOTSPOT,
        source = ActivitySource.EVENT,
        title = "الهوت سبوت شغّال",
        subtitle = "جهاز واحد متصل",
        accentHex = 0xFF34D399,
        rightText = "1",
        autoDismissMs = 3500L
    )

    fun flashlight(): IslandActivity = IslandActivity(
        id = "ev_flash",
        kind = ActivityKind.FLASHLIGHT,
        source = ActivitySource.EVENT,
        title = "الكشاف شغّال",
        subtitle = "اضغط مطولاً للإيقاف",
        accentHex = 0xFFFDE047,
        rightText = "ON",
        autoDismissMs = 3500L
    )

    fun privacyMicCam(): IslandActivity = IslandActivity(
        id = "ev_privacy",
        kind = ActivityKind.PRIVACY_MIC,
        source = ActivitySource.EVENT,
        title = "المايك والكاميرا شغالين",
        subtitle = "مؤشر الخصوصية (محاكاة)",
        accentHex = 0xFFFB923C,
        secondaryAccentHex = 0xFF34D399,
        privacyMic = true,
        privacyCam = true,
        autoDismissMs = 4500L
    )

    fun unlock(): IslandActivity = IslandActivity(
        id = "ev_unlock",
        kind = ActivityKind.UNLOCK,
        source = ActivitySource.EVENT,
        title = "أهلاً بيك 👋",
        subtitle = "تم فتح الجهاز",
        accentHex = 0xFF34D399,
        autoDismissMs = 2400L
    )
}
