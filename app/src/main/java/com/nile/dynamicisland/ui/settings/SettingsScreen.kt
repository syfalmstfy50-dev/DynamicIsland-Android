package com.nile.dynamicisland.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nile.dynamicisland.BuildConfig
import com.nile.dynamicisland.DynamicIslandApp
import com.nile.dynamicisland.core.model.ActivityToggles
import com.nile.dynamicisland.core.model.AnimationPreset
import com.nile.dynamicisland.core.model.AppFilterMode
import com.nile.dynamicisland.core.model.CalibrationConfig
import com.nile.dynamicisland.core.model.CutoutInfo
import com.nile.dynamicisland.core.model.IslandMode
import com.nile.dynamicisland.core.model.IslandSettings
import com.nile.dynamicisland.core.model.IslandUiState
import com.nile.dynamicisland.core.simulator.ActivitySimulator
import com.nile.dynamicisland.core.state.IslandStateHolder
import com.nile.dynamicisland.ui.theme.InterFontFamily
import com.nile.dynamicisland.ui.theme.IslandColors
import com.nile.dynamicisland.ui.util.PermissionHelper
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    settings: IslandSettings,
    uiState: IslandUiState,
    cutoutInfo: CutoutInfo,
    accessibilityEnabled: Boolean,
    notificationAccessEnabled: Boolean,
    batteryIgnored: Boolean,
    innerPadding: PaddingValues
) {
    val context = LocalContext.current
    val app = context.applicationContext as DynamicIslandApp
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAppPicker by remember { mutableStateOf(false) }

    if (showAppPicker) {
        AppPickerDialog(
            filterMode = settings.appFilterMode,
            activeSet = if (settings.appFilterMode == AppFilterMode.ONLY_SELECTED) settings.selectedPackages else settings.blockedPackages,
            onTogglePackage = { pkg ->
                scope.launch { app.settingsRepository.togglePackageInFilter(pkg, settings.appFilterMode) }
            },
            onDismiss = { showAppPicker = false }
        )
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(IslandColors.PureBlack)
                .padding(innerPadding)
        ) {
            // Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Dynamic Island",
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp,
                                color = IslandColors.TextPrimary
                            )
                        )
                        Text(
                            text = "المرحلة 3 • إصدار ${BuildConfig.VERSION_NAME}",
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                color = IslandColors.TextSecondary
                            )
                        )
                    }

                    StatusBadge(
                        active = accessibilityEnabled && notificationAccessEnabled,
                        activeText = "جاهزة ✓",
                        inactiveText = if (accessibilityEnabled) "ناقص الإشعارات" else "غير مفعّلة"
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Segmented tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(IslandColors.SurfaceCard)
                        .border(1.dp, IslandColors.BorderSubtle, RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("الصلاحيات", "الأنشطة", "المعايرة", "التجربة").forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) Color.White else Color.Transparent)
                                .clickable {
                                    app.haptics.tap()
                                    selectedTab = idx
                                }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = if (active) Color.Black else IslandColors.TextSecondary
                                )
                            )
                        }
                    }
                }
            }

            // Live feedback pill when user triggers a gesture or simulation
            uiState.lastGestureFeedback?.let { feedback ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(IslandColors.AccentCyan.copy(alpha = 0.14f))
                        .border(1.dp, IslandColors.AccentCyan.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = feedback,
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = IslandColors.AccentCyan
                        )
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> item {
                        PermissionsAndGeneralTab(
                            settings = settings,
                            accessibilityEnabled = accessibilityEnabled,
                            notificationAccessEnabled = notificationAccessEnabled,
                            batteryIgnored = batteryIgnored,
                            onOpenAppInfo = { PermissionHelper.openAppInfoForRestrictedSettings(context) },
                            onOpenAccessibility = { PermissionHelper.openAccessibilitySettings(context) },
                            onOpenNotifications = { PermissionHelper.openNotificationListenerSettings(context) },
                            onRequestBattery = { PermissionHelper.requestIgnoreBatteryOptimizations(context) },
                            onOpenXosAutostart = { PermissionHelper.openXosAutostartSettings(context) },
                            onToggleEnabled = { scope.launch { app.settingsRepository.updateEnabled(it) } },
                            onToggleIdle = { scope.launch { app.settingsRepository.updateShowIdlePill(it) } },
                            onToggleGooey = { scope.launch { app.settingsRepository.updateGooey(it) } },
                            onToggleHaptics = { scope.launch { app.settingsRepository.updateHaptics(it) } },
                            onToggleHighHz = { scope.launch { app.settingsRepository.updateHighRefreshRate(it) } },
                            onToggleHideLandscape = { scope.launch { app.settingsRepository.updateAutoHideLandscape(it) } }
                        )
                    }

                    1 -> item {
                        ActivitiesAndAppsTab(
                            settings = settings,
                            notificationAccessEnabled = notificationAccessEnabled,
                            onOpenNotifications = { PermissionHelper.openNotificationListenerSettings(context) },
                            onUpdateToggles = { toggles -> scope.launch { app.settingsRepository.updateActivityToggles(toggles) } },
                            onChangeFilterMode = { mode ->
                                app.haptics.tap()
                                scope.launch { app.settingsRepository.updateAppFilterMode(mode) }
                            },
                            onOpenAppPicker = {
                                app.haptics.tap()
                                showAppPicker = true
                            }
                        )
                    }

                    2 -> item {
                        CalibrationTab(
                            settings = settings,
                            cutoutInfo = cutoutInfo,
                            onUpdateCalibration = { cfg -> scope.launch { app.settingsRepository.updateCalibration(cfg) } },
                            onResetCalibration = { scope.launch { app.settingsRepository.resetCalibration() } },
                            onSelectPreset = { preset ->
                                app.haptics.tap()
                                scope.launch { app.settingsRepository.updatePreset(preset) }
                            }
                        )
                    }

                    3 -> item {
                        SimulatorTab(
                            uiState = uiState,
                            accessibilityEnabled = accessibilityEnabled,
                            onHapticTap = { app.haptics.tap() }
                        )
                    }
                }

                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun PermissionsAndGeneralTab(
    settings: IslandSettings,
    accessibilityEnabled: Boolean,
    notificationAccessEnabled: Boolean,
    batteryIgnored: Boolean,
    onOpenAppInfo: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenNotifications: () -> Unit,
    onRequestBattery: () -> Unit,
    onOpenXosAutostart: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleIdle: (Boolean) -> Unit,
    onToggleGooey: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleHighHz: (Boolean) -> Unit,
    onToggleHideLandscape: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard(title = "خطوات التشغيل (Infinix Hot 50i / XOS)") {
            PermissionStepCard(
                stepNumber = "1",
                title = "السماح بالإعدادات المقيدة (Allow restricted settings)",
                description = "لأن التطبيق متثبّت بملف APK خارج المتجر: افتح معلومات التطبيق ← اضغط التلات نقط فوق (⋮) ← اختار Allow restricted settings.",
                statusText = null,
                isDone = accessibilityEnabled && notificationAccessEnabled,
                buttonText = "افتح معلومات التطبيق",
                onClick = onOpenAppInfo
            )

            Spacer(Modifier.height(10.dp))

            PermissionStepCard(
                stepNumber = "2",
                title = "تشغيل خدمة إمكانية الوصول (AccessibilityService)",
                description = "عشان الجزيرة تظهر فوق الكاميرا الأمامية وشريط الحالة.",
                statusText = if (accessibilityEnabled) "مفعّلة ✓" else "مطلوبة",
                isDone = accessibilityEnabled,
                buttonText = if (accessibilityEnabled) "فتح الإعدادات" else "تفعيل الخدمة",
                onClick = onOpenAccessibility
            )

            Spacer(Modifier.height(10.dp))

            PermissionStepCard(
                stepNumber = "3",
                title = "الوصول للإشعارات (NotificationListener) — جديد!",
                description = "مطلوبة لقراءة الموسيقى الحقيقية، الرسائل مع الرد السريع، التحميلات، الدليفري، المشاوير، والمباريات.",
                statusText = if (notificationAccessEnabled) "مفعّلة ✓" else "مطلوبة",
                isDone = notificationAccessEnabled,
                buttonText = if (notificationAccessEnabled) "فتح الإعدادات" else "تفعيل الإشعارات",
                onClick = onOpenNotifications
            )

            Spacer(Modifier.height(10.dp))

            PermissionStepCard(
                stepNumber = "4",
                title = "إيقاف قيود البطارية (XOS)",
                description = "عشان نظام XOS ما يقفلش الجزيرة أو خدمة الإشعارات في الخلفية.",
                statusText = if (batteryIgnored) "مظبوط ✓" else "موصى به",
                isDone = batteryIgnored,
                buttonText = "استثناء من البطارية",
                onClick = onRequestBattery
            )

            Spacer(Modifier.height(8.dp))

            OutlinedButton(
                onClick = onOpenXosAutostart,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    "افتح Phone Master / Autostart في XOS",
                    style = TextStyle(fontFamily = InterFontFamily, fontSize = 12.sp, color = IslandColors.TextPrimary)
                )
            }
        }

        SectionCard(title = "الإعدادات الأساسية") {
            SettingToggleRow("تفعيل الجزيرة", "إظهار أو إخفاء الجزيرة فوق الكاميرا", settings.enabled, onToggleEnabled)
            SettingToggleRow("إظهار الكبسولة وقت الخمول (Idle)", "تفضل ظاهرة حوالين الكاميرا لو مفيش أنشطة", settings.showIdlePill, onToggleIdle)
            SettingToggleRow("تأثير الانقسام السائل (Gooey)", "جسر مرن أثناء فصل أو دمج الفقاعة", settings.gooeyEnabled, onToggleGooey)
            SettingToggleRow("الاهتزازات (Haptics)", "اهتزاز خفيف مع كل ضغطة أو سحبة", settings.hapticsEnabled, onToggleHaptics)
            SettingToggleRow("أعلى معدل تحديث (120Hz)", "طلب أعلى تردد للشاشة أثناء حركة الجزيرة", settings.highRefreshRate, onToggleHighHz)
            SettingToggleRow("إخفاء تلقائي في الوضع الأفقي", "مفيد في الألعاب والفيديو بالعرض", settings.autoHideLandscape, onToggleHideLandscape)
        }
    }
}

@Composable
private fun ActivitiesAndAppsTab(
    settings: IslandSettings,
    notificationAccessEnabled: Boolean,
    onOpenNotifications: () -> Unit,
    onUpdateToggles: (ActivityToggles) -> Unit,
    onChangeFilterMode: (AppFilterMode) -> Unit,
    onOpenAppPicker: () -> Unit
) {
    val t = settings.activityToggles
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!notificationAccessEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(IslandColors.AccentOrange.copy(alpha = 0.14f))
                    .border(1.dp, IslandColors.AccentOrange.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                    .clickable { onOpenNotifications() }
                    .padding(12.dp)
            ) {
                Text(
                    "اضغط هنا لتفعيل صلاحية الإشعارات عشان الموسيقى والرسائل الحقيقية يظهروا في الجزيرة.",
                    style = TextStyle(fontFamily = InterFontFamily, fontSize = 12.sp, color = IslandColors.AccentOrange)
                )
            }
        }

        SectionCard(title = "الأنشطة الحقيقية (المرحلة 2 و 3)") {
            SettingToggleRow("المكالمات (تليفون + واتساب) — جديد!", "عرض المتصل، رد، رفض، إنهاء، وعداد الوقت", t.callsEnabled) {
                onUpdateToggles(t.copy(callsEnabled = it))
            }
            SettingToggleRow("التايمرات والستوب ووتش والمنبهات — جديد!", "تشغيل أكتر من تايمر، إيقاف مؤقت، وغفوة/إيقاف", t.timersEnabled) {
                onUpdateToggles(t.copy(timersEnabled = it))
            }
            SettingToggleRow("ملاحة Google Maps — جديد!", "سهم الاتجاه والمسافة والوقت المتبقي", t.navigationEnabled) {
                onUpdateToggles(t.copy(navigationEnabled = it))
            }
            SettingToggleRow("الموسيقى والميديا (MediaSession)", "غلاف الألبوم، موجة صوتية ملونة، تحكم وتقديم", t.musicEnabled) {
                onUpdateToggles(t.copy(musicEnabled = it))
            }
            SettingToggleRow("الرسائل والرد السريع", "واتساب، تيليجرام، ماسنجر + رد فوري أو بالكتابة", t.messagesEnabled) {
                onUpdateToggles(t.copy(messagesEnabled = it))
            }
            SettingToggleRow("التحميلات (Downloads)", "شريط تقدم حي من المتصفح ومتجر Play", t.downloadsEnabled) {
                onUpdateToggles(t.copy(downloadsEnabled = it))
            }
            SettingToggleRow("طلبات الدليفري", "طلبات، المنيوز، مرسول، وغيرها", t.deliveryEnabled) {
                onUpdateToggles(t.copy(deliveryEnabled = it))
            }
            SettingToggleRow("المشاوير (Rides)", "أوبر، كريم، إندرايف، ديدي", t.rideEnabled) {
                onUpdateToggles(t.copy(rideEnabled = it))
            }
            SettingToggleRow("نتائج المباريات الحية", "Sofascore، FotMob، 365Scores، FilGoal", t.sportsEnabled) {
                onUpdateToggles(t.copy(sportsEnabled = it))
            }
        }

        SectionCard(title = "تايمر وستوب ووتش مدمج (سريع)") {
            Text(
                "تقدر تشغّل أكتر من تايمر حقيقي جوّا الجزيرة مباشرة، حتى لو ساعة XOS بتخفي العد التنازلي في الإشعار:",
                style = TextStyle(fontFamily = InterFontFamily, fontSize = 11.sp, color = IslandColors.TextSecondary)
            )
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SimChip("1 د", IslandColors.AccentOrange) { IslandStateHolder.startBuiltInTimer("تايمر 1 دقيقة", 60L) }
                SimChip("3 د", IslandColors.AccentOrange) { IslandStateHolder.startBuiltInTimer("تايمر الشاي", 180L) }
                SimChip("5 د", IslandColors.AccentOrange) { IslandStateHolder.startBuiltInTimer("تايمر 5 دقائق", 300L) }
                SimChip("10 د", IslandColors.AccentOrange) { IslandStateHolder.startBuiltInTimer("تايمر 10 دقائق", 600L) }
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SimChip("تشغيل ستوب ووتش", Color(0xFFFBBF24)) { IslandStateHolder.startBuiltInStopwatch() }
                SimChip("تايمر تجريبي 10 ثواني", Color(0xFFF43F5E)) { IslandStateHolder.startBuiltInTimer("اختبار تنبيه", 10L) }
            }
        }

        SectionCard(title = "فلتر التطبيقات المسموح لها") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppFilterMode.entries.forEach { mode ->
                    val selected = settings.appFilterMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) IslandColors.AccentCyan.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.04f))
                            .border(
                                1.dp,
                                if (selected) IslandColors.AccentCyan else IslandColors.BorderSubtle,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onChangeFilterMode(mode) }
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            mode.labelAr,
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) IslandColors.AccentCyan else IslandColors.TextSecondary
                            )
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            val count = if (settings.appFilterMode == AppFilterMode.ONLY_SELECTED) {
                settings.selectedPackages.size
            } else {
                settings.blockedPackages.size
            }

            Button(
                onClick = onOpenAppPicker,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White.copy(alpha = 0.12f),
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = if (settings.appFilterMode == AppFilterMode.ONLY_SELECTED) {
                        "اختيار التطبيقات المسموح لها ($count)"
                    } else {
                        "اختيار التطبيقات المقفولة ($count)"
                    },
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun CalibrationTab(
    settings: IslandSettings,
    cutoutInfo: CutoutInfo,
    onUpdateCalibration: (CalibrationConfig) -> Unit,
    onResetCalibration: () -> Unit,
    onSelectPreset: (AnimationPreset) -> Unit
) {
    val cfg = settings.calibration

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard(title = "معلومات فتحة الكاميرا (DisplayCutout)") {
            val status = if (cutoutInfo.detected) "تم الكشف التلقائي ✓" else "لم يتم الكشف — وضع افتراضي"
            Text(
                text = status,
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (cutoutInfo.detected) IslandColors.AccentGreen else IslandColors.AccentOrange
                )
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Center X: ${cutoutInfo.centerXpx}px • Top Y: ${cutoutInfo.topYpx}px • Size: ${cutoutInfo.widthPx}×${cutoutInfo.heightPx}px\n" +
                    "Screen: ${cutoutInfo.screenWidthPx}×${cutoutInfo.screenHeightPx} • ${cutoutInfo.refreshRateHz.toInt()} Hz",
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 11.sp,
                    color = IslandColors.TextSecondary,
                    fontFeatureSettings = "tnum"
                )
            )
        }

        SectionCard(title = "المعايرة اليدوية (X / Y / Width / Height)") {
            SettingToggleRow(
                "الكشف التلقائي للكاميرا",
                "اضبط المركز أوتوماتيك وبعدها عدّل بالملي بالسلايدر",
                cfg.autoDetectCutout
            ) { onUpdateCalibration(cfg.copy(autoDetectCutout = it)) }

            Spacer(Modifier.height(6.dp))

            CalibrationSliderRow("إزاحة أفقية (X)", cfg.offsetXdp, -60f..60f, "dp") {
                onUpdateCalibration(cfg.copy(offsetXdp = it))
            }
            CalibrationSliderRow("إزاحة رأسية (Y)", cfg.offsetYdp, -24f..44f, "dp") {
                onUpdateCalibration(cfg.copy(offsetYdp = it))
            }
            CalibrationSliderRow("العرض (Width)", cfg.widthDp, 64f..180f, "dp") {
                onUpdateCalibration(cfg.copy(widthDp = it))
            }
            CalibrationSliderRow("الارتفاع (Height)", cfg.heightDp, 24f..46f, "dp") {
                onUpdateCalibration(cfg.copy(heightDp = it))
            }

            Spacer(Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onResetCalibration,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("إعادة الضبط", style = TextStyle(fontFamily = InterFontFamily, color = Color.White, fontSize = 12.sp))
                }
                Button(
                    onClick = { IslandStateHolder.simulateSplitDemo() },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IslandColors.AccentCyan, contentColor = Color.Black)
                ) {
                    Text("معاينة Split", style = TextStyle(fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp))
                }
            }
        }

        SectionCard(title = "نمط الأنيميشن (Animation Presets)") {
            AnimationPreset.entries.forEach { preset ->
                val selected = settings.animationPreset == preset
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) IslandColors.AccentCyan.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.04f))
                        .border(
                            1.dp,
                            if (selected) IslandColors.AccentCyan else IslandColors.BorderSubtle,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable {
                            onSelectPreset(preset)
                            IslandStateHolder.toggleExpand()
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            preset.displayNameAr,
                            style = TextStyle(fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Color.White)
                        )
                        Text(
                            preset.subtitleAr,
                            style = TextStyle(fontFamily = InterFontFamily, fontSize = 11.sp, color = IslandColors.TextSecondary)
                        )
                    }
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(IslandColors.AccentCyan)
                        )
                    }
                }
            }
        }

        SectionCard(title = "دليل الإيماءات (مع Haptics)") {
            GestureRow("ضغطة واحدة (Tap)", "توسيع الجزيرة (أو فتح التطبيق لو موسّعة)")
            GestureRow("ضغطة طويلة (Long Press)", "فتح التطبيق مباشرة (أو الطي)")
            GestureRow("سحب لفوق (Swipe Up)", "طي البطاقة")
            GestureRow("سحب لتحت (Swipe Down)", "فتح البحث / Gemini")
            GestureRow("سحب بالعرض (Swipe Across)", "التنقل بين الأنشطة")
            GestureRow("ضغطة على الفقاعة (Bubble)", "التبديل السريع مع النشاط الرئيسي")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SimulatorTab(
    uiState: IslandUiState,
    accessibilityEnabled: Boolean,
    onHapticTap: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!accessibilityEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(IslandColors.AccentOrange.copy(alpha = 0.14f))
                    .border(1.dp, IslandColors.AccentOrange.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Text(
                    "فعّل خدمة AccessibilityService من تبويب (الصلاحيات) عشان تشوف الجزيرة فوق الكاميرا وتجرّب الزراير دي.",
                    style = TextStyle(fontFamily = InterFontFamily, fontSize = 12.sp, color = IslandColors.AccentOrange)
                )
            }
        }

        SectionCard(title = "تحكم سريع في الحالة") {
            Text(
                "الحالة الحالية: ${uiState.mode.name} • عدد الأنشطة: ${uiState.totalActivities}/3",
                style = TextStyle(fontFamily = InterFontFamily, fontSize = 11.sp, color = IslandColors.TextSecondary, fontFeatureSettings = "tnum")
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SimChip("Idle (تصفير)", Color(0xFF475569)) { onHapticTap(); IslandStateHolder.clearAll() }
                SimChip(if (uiState.mode == IslandMode.EXPANDED) "طي البطاقة" else "توسيع", IslandColors.AccentCyan) {
                    onHapticTap()
                    IslandStateHolder.toggleExpand()
                }
                SimChip("Split (نشاطين)", IslandColors.AccentPurple) { onHapticTap(); IslandStateHolder.simulateSplitDemo() }
                SimChip("3 أنشطة (الحد الأقصى)", IslandColors.AccentGreen) { onHapticTap(); IslandStateHolder.simulateThreeActivitiesDemo() }
            }
        }

        SectionCard(title = "الموسيقى والمكالمات") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SimChip("موسيقى (Waveform)", Color(0xFF22D3EE)) { onHapticTap(); IslandStateHolder.pushActivity(ActivitySimulator.music()) }
                SimChip("مكالمة واردة", Color(0xFF34D399)) { onHapticTap(); IslandStateHolder.pushActivity(ActivitySimulator.phoneCall(incoming = true)) }
                SimChip("مكالمة نشطة", Color(0xFF10B981)) { onHapticTap(); IslandStateHolder.pushActivity(ActivitySimulator.phoneCall(incoming = false)) }
                SimChip("واتساب مكالمة", Color(0xFF25D366)) { onHapticTap(); IslandStateHolder.pushActivity(ActivitySimulator.whatsappCall(incoming = true)) }
            }
        }

        SectionCard(title = "الوقت والملاحة") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SimChip("تايمر", Color(0xFFFB923C)) { onHapticTap(); IslandStateHolder.pushActivity(ActivitySimulator.timer()) }
                SimChip("ستوب ووتش", Color(0xFFFBBF24)) { onHapticTap(); IslandStateHolder.pushActivity(ActivitySimulator.stopwatch()) }
                SimChip("منبه", Color(0xFFF43F5E)) { onHapticTap(); IslandStateHolder.pushActivity(ActivitySimulator.alarm(), expandImmediately = true) }
                SimChip("Google Maps", Color(0xFF38BDF8)) { onHapticTap(); IslandStateHolder.pushActivity(ActivitySimulator.navigation()) }
            }
        }

        SectionCard(title = "الرسائل والتقدم الحي") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SimChip("رسالة + رد سريع", Color(0xFF25D366)) { onHapticTap(); IslandStateHolder.pushActivity(ActivitySimulator.message(), expandImmediately = true) }
                SimChip("دليفري", Color(0xFFFF6B35)) { onHapticTap(); IslandStateHolder.pushActivity(ActivitySimulator.delivery()) }
                SimChip("مشوار (Ride)", Color(0xFF10B981)) { onHapticTap(); IslandStateHolder.pushActivity(ActivitySimulator.ride()) }
                SimChip("تحميل", Color(0xFF60A5FA)) { onHapticTap(); IslandStateHolder.pushActivity(ActivitySimulator.download()) }
                SimChip("ماتش كورة", Color(0xFFEF4444)) { onHapticTap(); IslandStateHolder.pushActivity(ActivitySimulator.sports()) }
            }
        }

        SectionCard(title = "أحداث النظام (محاكاة المرحلة 1)") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SimChip("شحن %", Color(0xFF34D399)) { onHapticTap(); IslandStateHolder.pushActivity(ActivitySimulator.charging()) }
                SimChip("بطارية ضعيفة", Color(0xFFEF4444)) { onHapticTap(); IslandStateHolder.pushActivity(ActivitySimulator.lowBattery()) }
                SimChip("صامت", Color(0xFFF43F5E)) { onHapticTap(); IslandStateHolder.pushActivity(ActivitySimulator.ringerMode(true)) }
                SimChip("اهتزاز", Color(0xFFFBBF24)) { onHapticTap(); IslandStateHolder.pushActivity(ActivitySimulator.ringerMode(false)) }
                SimChip("عدم الإزعاج", Color(0xFF8B5CF6)) { onHapticTap(); IslandStateHolder.pushActivity(ActivitySimulator.dnd()) }
                SimChip("سماعة بلوتوث", Color(0xFF38BDF8)) { onHapticTap(); IslandStateHolder.pushActivity(ActivitySimulator.earbuds()) }
                SimChip("تسجيل الشاشة", Color(0xFFEF4444)) { onHapticTap(); IslandStateHolder.pushActivity(ActivitySimulator.screenRecord()) }
                SimChip("هوت سبوت", Color(0xFF34D399)) { onHapticTap(); IslandStateHolder.pushActivity(ActivitySimulator.hotspot()) }
                SimChip("الكشاف", Color(0xFFFDE047)) { onHapticTap(); IslandStateHolder.pushActivity(ActivitySimulator.flashlight()) }
                SimChip("مايك / كاميرا", Color(0xFFFB923C)) { onHapticTap(); IslandStateHolder.pushActivity(ActivitySimulator.privacyMicCam()) }
                SimChip("أنيميشن الفتح", Color(0xFF34D399)) { onHapticTap(); IslandStateHolder.pushActivity(ActivitySimulator.unlock()) }
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(IslandColors.SurfaceCard)
            .border(1.dp, IslandColors.BorderSubtle, RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Text(
            text = title,
            style = TextStyle(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = IslandColors.TextPrimary
            )
        )
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun PermissionStepCard(
    stepNumber: String,
    title: String,
    description: String,
    statusText: String?,
    isDone: Boolean,
    buttonText: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .border(
                1.dp,
                if (isDone) IslandColors.AccentGreen.copy(alpha = 0.35f) else IslandColors.BorderSubtle,
                RoundedCornerShape(14.dp)
            )
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (isDone) IslandColors.AccentGreen else Color.White.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        stepNumber,
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDone) Color.Black else Color.White
                        )
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    title,
                    style = TextStyle(fontFamily = InterFontFamily, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                )
            }
            statusText?.let {
                StatusBadge(active = isDone, activeText = it, inactiveText = it)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            description,
            style = TextStyle(fontFamily = InterFontFamily, fontSize = 11.sp, color = IslandColors.TextSecondary, lineHeight = 16.sp)
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = onClick,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isDone) Color.White.copy(alpha = 0.12f) else IslandColors.AccentCyan,
                contentColor = if (isDone) Color.White else Color.Black
            ),
            modifier = Modifier.height(36.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
        ) {
            Text(buttonText, style = TextStyle(fontFamily = InterFontFamily, fontSize = 12.sp, fontWeight = FontWeight.SemiBold))
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = TextStyle(fontFamily = InterFontFamily, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color.White))
            Text(subtitle, style = TextStyle(fontFamily = InterFontFamily, fontSize = 11.sp, color = IslandColors.TextSecondary))
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = IslandColors.AccentCyan
            )
        )
    }
}

@Composable
private fun CalibrationSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    unit: String,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = TextStyle(fontFamily = InterFontFamily, fontSize = 12.sp, color = Color.White))
            Text(
                "${"%.0f".format(value)} $unit",
                style = TextStyle(fontFamily = InterFontFamily, fontSize = 12.sp, color = IslandColors.AccentCyan, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = IslandColors.AccentCyan,
                inactiveTrackColor = Color.White.copy(alpha = 0.14f)
            )
        )
    }
}

@Composable
private fun GestureRow(gesture: String, action: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(gesture, style = TextStyle(fontFamily = InterFontFamily, fontSize = 12.sp, color = Color.White))
        Text(action, style = TextStyle(fontFamily = InterFontFamily, fontSize = 12.sp, color = IslandColors.TextSecondary))
    }
}

@Composable
private fun SimChip(label: String, accent: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.15f))
            .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Text(
            label,
            style = TextStyle(
                fontFamily = InterFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White
            )
        )
    }
}

@Composable
private fun StatusBadge(active: Boolean, activeText: String, inactiveText: String) {
    val color = if (active) IslandColors.AccentGreen else IslandColors.AccentOrange
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.45f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            if (active) activeText else inactiveText,
            style = TextStyle(fontFamily = InterFontFamily, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = color)
        )
    }
}
