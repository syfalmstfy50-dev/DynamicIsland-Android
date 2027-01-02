package com.nile.dynamicisland

import com.nile.dynamicisland.core.model.ActivityKind
import com.nile.dynamicisland.core.model.AppFilterMode
import com.nile.dynamicisland.core.model.IslandSettings
import com.nile.dynamicisland.core.notifications.NotificationClassifier
import com.nile.dynamicisland.core.notifications.NotificationMeta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationClassifierTest {

    @Test
    fun ignoresOwnPackageSummaryAndMediaNotifications() {
        assertNull(
            NotificationClassifier.classify(
                NotificationMeta("com.nile.dynamicisland", "Hi", "Test")
            )
        )
        assertNull(
            NotificationClassifier.classify(
                NotificationMeta("com.whatsapp", "5 messages", "Chat", isGroupSummary = true)
            )
        )
        assertNull(
            NotificationClassifier.classify(
                NotificationMeta("com.spotify.music", "Song", "Artist", isMediaNotification = true)
            )
        )
    }

    @Test
    fun classifiesDownloadAndFormatsPercentage() {
        val meta = NotificationMeta(
            packageName = "com.android.chrome",
            title = "Downloading file.apk",
            text = "42 MB / 62 MB",
            category = "progress",
            isOngoing = true,
            hasProgress = true,
            progress = 68,
            progressMax = 100
        )
        assertEquals(ActivityKind.DOWNLOAD, NotificationClassifier.classify(meta))
        assertEquals("68%", NotificationClassifier.extractCompactRightText(ActivityKind.DOWNLOAD, meta))
        assertEquals(0.68f, NotificationClassifier.extractProgressFraction(meta) ?: 0f, 0.001f)
    }

    @Test
    fun classifiesDeliveryAndRideWithEta() {
        val talabat = NotificationMeta(
            packageName = "com.talabat",
            title = "طلبك في الطريق إليك",
            text = "المندوب هيوصل خلال 6 دقائق",
            isOngoing = true
        )
        assertEquals(ActivityKind.DELIVERY, NotificationClassifier.classify(talabat))
        assertEquals("6 د", NotificationClassifier.extractCompactRightText(ActivityKind.DELIVERY, talabat))

        val uber = NotificationMeta(
            packageName = "com.ubercab",
            title = "Driver arriving",
            text = "Arriving in 3 min",
            isOngoing = true
        )
        assertEquals(ActivityKind.RIDE, NotificationClassifier.classify(uber))
        assertEquals("3 د", NotificationClassifier.extractCompactRightText(ActivityKind.RIDE, uber))
    }

    @Test
    fun classifiesLiveSportsScores() {
        val meta = NotificationMeta(
            packageName = "com.sofascore.results",
            title = "Al Ahly 2 - 1 Zamalek",
            text = "Live 78' • Second half",
            isOngoing = true
        )
        assertEquals(ActivityKind.SPORTS, NotificationClassifier.classify(meta))
        assertEquals("78'", NotificationClassifier.extractCompactRightText(ActivityKind.SPORTS, meta))
    }

    @Test
    fun classifiesMessagesWithReplyAction() {
        val msg = NotificationMeta(
            packageName = "com.whatsapp",
            title = "أحمد",
            text = "فينك يا صاحبي؟",
            category = "msg",
            hasReplyAction = true
        )
        assertEquals(ActivityKind.MESSAGE, NotificationClassifier.classify(msg))
    }

    @Test
    fun enforcesAppFilterModes() {
        val blockedMode = IslandSettings(
            appFilterMode = AppFilterMode.ALL_EXCEPT_BLOCKED,
            blockedPackages = setOf("com.spam.app")
        )
        assertTrue(blockedMode.isPackageAllowed("com.whatsapp"))
        assertFalse(blockedMode.isPackageAllowed("com.spam.app"))

        val selectedMode = IslandSettings(
            appFilterMode = AppFilterMode.ONLY_SELECTED,
            selectedPackages = setOf("com.whatsapp", "com.spotify.music")
        )
        assertTrue(selectedMode.isPackageAllowed("com.whatsapp"))
        assertFalse(selectedMode.isPackageAllowed("com.other.app"))
    }

    @Test
    fun classifiesPhoneAndWhatsappCalls() {
        val phoneCall = NotificationMeta(
            packageName = "com.google.android.dialer",
            title = "أحمد محمود",
            text = "Incoming call",
            category = "call",
            isOngoing = true,
            isCallStyle = true,
            hasAnswerAction = true,
            hasDeclineAction = true
        )
        assertEquals(ActivityKind.PHONE_CALL, NotificationClassifier.classify(phoneCall))

        val waCall = NotificationMeta(
            packageName = "com.whatsapp",
            title = "سارة علي",
            text = "مكالمة صوتية واردة",
            isOngoing = true,
            hasAnswerAction = true,
            hasDeclineAction = true
        )
        assertEquals(ActivityKind.WHATSAPP_CALL, NotificationClassifier.classify(waCall))
    }

    @Test
    fun classifiesAlarmsTimersAndStopwatch() {
        val alarm = NotificationMeta(
            packageName = "com.transsion.deskclock",
            title = "منبه الفجر",
            text = "05:15 ص",
            category = "alarm",
            hasSnoozeAction = true,
            hasStopAction = true
        )
        assertEquals(ActivityKind.ALARM, NotificationClassifier.classify(alarm))

        val timer = NotificationMeta(
            packageName = "com.google.android.deskclock",
            title = "Timer",
            text = "02:30",
            isOngoing = true,
            usesChronometer = true,
            isCountDownChronometer = true
        )
        assertEquals(ActivityKind.TIMER, NotificationClassifier.classify(timer))
        assertEquals(150L, NotificationClassifier.extractSecondsFromText("02:30"))

        val sw = NotificationMeta(
            packageName = "com.google.android.deskclock",
            title = "Stopwatch",
            text = "01:05",
            isOngoing = true,
            usesChronometer = true,
            isCountDownChronometer = false
        )
        assertEquals(ActivityKind.STOPWATCH, NotificationClassifier.classify(sw))
    }

    @Test
    fun classifiesGoogleMapsNavigationAndDirections() {
        val mapsAr = NotificationMeta(
            packageName = "com.google.android.apps.maps",
            title = "انعطف يميناً بعد 250 م",
            text = "شارع التسعين • 14 د",
            category = "navigation",
            isOngoing = true
        )
        assertEquals(ActivityKind.NAVIGATION, NotificationClassifier.classify(mapsAr))
        assertEquals("250 م", NotificationClassifier.extractCompactRightText(ActivityKind.NAVIGATION, mapsAr))
        assertEquals(
            com.nile.dynamicisland.core.model.NavDirection.RIGHT,
            NotificationClassifier.parseNavDirection("${mapsAr.title} ${mapsAr.text}")
        )
        assertEquals(
            com.nile.dynamicisland.core.model.NavDirection.LEFT,
            NotificationClassifier.parseNavDirection("Turn left in 100 m")
        )
        assertEquals(
            com.nile.dynamicisland.core.model.NavDirection.UTURN,
            NotificationClassifier.parseNavDirection("استدر للخلف عند الدوار")
        )
    }
}
