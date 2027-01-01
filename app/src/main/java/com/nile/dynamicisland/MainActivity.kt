package com.nile.dynamicisland

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nile.dynamicisland.core.cutout.CutoutDetector
import com.nile.dynamicisland.core.model.IslandSettings
import com.nile.dynamicisland.core.state.IslandStateHolder
import com.nile.dynamicisland.ui.settings.SettingsScreen
import com.nile.dynamicisland.ui.theme.DynamicIslandTheme
import com.nile.dynamicisland.ui.theme.IslandColors
import com.nile.dynamicisland.ui.util.PermissionHelper

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as DynamicIslandApp

        setContent {
            val settings by app.settingsRepository.settingsFlow.collectAsState(initial = IslandSettings())
            val uiState by IslandStateHolder.state.collectAsState()
            val lifecycleOwner = LocalLifecycleOwner.current

            var accessibilityEnabled by remember { mutableStateOf(PermissionHelper.isAccessibilityServiceEnabled(this)) }
            var notificationAccessEnabled by remember { mutableStateOf(PermissionHelper.isNotificationListenerEnabled(this)) }
            var batteryIgnored by remember { mutableStateOf(PermissionHelper.isIgnoringBatteryOptimizations(this)) }
            var cutoutInfo by remember { mutableStateOf(CutoutDetector.detect(this)) }

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        accessibilityEnabled = PermissionHelper.isAccessibilityServiceEnabled(this@MainActivity)
                        notificationAccessEnabled = PermissionHelper.isNotificationListenerEnabled(this@MainActivity)
                        batteryIgnored = PermissionHelper.isIgnoringBatteryOptimizations(this@MainActivity)
                        cutoutInfo = CutoutDetector.detect(this@MainActivity)
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            DynamicIslandTheme {
                Scaffold(containerColor = IslandColors.PureBlack) { innerPadding ->
                    SettingsScreen(
                        settings = settings,
                        uiState = uiState,
                        cutoutInfo = cutoutInfo,
                        accessibilityEnabled = accessibilityEnabled,
                        notificationAccessEnabled = notificationAccessEnabled,
                        batteryIgnored = batteryIgnored,
                        innerPadding = innerPadding
                    )
                }
            }
        }
    }
}
