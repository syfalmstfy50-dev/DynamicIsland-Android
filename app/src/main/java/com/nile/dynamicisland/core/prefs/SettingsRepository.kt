package com.nile.dynamicisland.core.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nile.dynamicisland.core.model.ActivityToggles
import com.nile.dynamicisland.core.model.AnimationPreset
import com.nile.dynamicisland.core.model.AppFilterMode
import com.nile.dynamicisland.core.model.CalibrationConfig
import com.nile.dynamicisland.core.model.IslandSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.islandDataStore: DataStore<Preferences> by preferencesDataStore(name = "dynamic_island_prefs")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val ENABLED = booleanPreferencesKey("enabled")
        val OFFSET_X = floatPreferencesKey("offset_x_dp")
        val OFFSET_Y = floatPreferencesKey("offset_y_dp")
        val WIDTH_DP = floatPreferencesKey("width_dp")
        val HEIGHT_DP = floatPreferencesKey("height_dp")
        val AUTO_DETECT = booleanPreferencesKey("auto_detect_cutout")
        val PRESET = stringPreferencesKey("animation_preset")
        val GOOEY = booleanPreferencesKey("gooey_enabled")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val AUTO_HIDE_FULLSCREEN = booleanPreferencesKey("auto_hide_fullscreen")
        val AUTO_HIDE_LANDSCAPE = booleanPreferencesKey("auto_hide_landscape")
        val SHOW_IDLE_PILL = booleanPreferencesKey("show_idle_pill")
        val HIGH_REFRESH_RATE = booleanPreferencesKey("high_refresh_rate")
        val PRIVACY_DOT = booleanPreferencesKey("privacy_dot_enabled")

        // Phase 2 & 3: per-activity toggles & app filter
        val ACT_MUSIC = booleanPreferencesKey("act_music_enabled")
        val ACT_MESSAGES = booleanPreferencesKey("act_messages_enabled")
        val ACT_DOWNLOADS = booleanPreferencesKey("act_downloads_enabled")
        val ACT_DELIVERY = booleanPreferencesKey("act_delivery_enabled")
        val ACT_RIDE = booleanPreferencesKey("act_ride_enabled")
        val ACT_SPORTS = booleanPreferencesKey("act_sports_enabled")
        val ACT_CALLS = booleanPreferencesKey("act_calls_enabled")
        val ACT_TIMERS = booleanPreferencesKey("act_timers_enabled")
        val ACT_NAVIGATION = booleanPreferencesKey("act_navigation_enabled")
        val APP_FILTER_MODE = stringPreferencesKey("app_filter_mode")
        val SELECTED_PACKAGES = stringSetPreferencesKey("selected_packages")
        val BLOCKED_PACKAGES = stringSetPreferencesKey("blocked_packages")
    }

    val settingsFlow: Flow<IslandSettings> = context.islandDataStore.data.map { prefs ->
        val presetName = prefs[Keys.PRESET] ?: AnimationPreset.FLUID.name
        val preset = runCatching { AnimationPreset.valueOf(presetName) }.getOrDefault(AnimationPreset.FLUID)

        val filterName = prefs[Keys.APP_FILTER_MODE] ?: AppFilterMode.ALL_EXCEPT_BLOCKED.name
        val filterMode = runCatching { AppFilterMode.valueOf(filterName) }.getOrDefault(AppFilterMode.ALL_EXCEPT_BLOCKED)

        IslandSettings(
            enabled = prefs[Keys.ENABLED] ?: true,
            calibration = CalibrationConfig(
                offsetXdp = prefs[Keys.OFFSET_X] ?: 0f,
                offsetYdp = prefs[Keys.OFFSET_Y] ?: 0f,
                widthDp = prefs[Keys.WIDTH_DP] ?: 104f,
                heightDp = prefs[Keys.HEIGHT_DP] ?: 32f,
                autoDetectCutout = prefs[Keys.AUTO_DETECT] ?: true
            ),
            animationPreset = preset,
            gooeyEnabled = prefs[Keys.GOOEY] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            autoHideFullscreen = prefs[Keys.AUTO_HIDE_FULLSCREEN] ?: true,
            autoHideLandscape = prefs[Keys.AUTO_HIDE_LANDSCAPE] ?: false,
            showIdlePill = prefs[Keys.SHOW_IDLE_PILL] ?: true,
            highRefreshRate = prefs[Keys.HIGH_REFRESH_RATE] ?: true,
            privacyDotEnabled = prefs[Keys.PRIVACY_DOT] ?: true,
            activityToggles = ActivityToggles(
                musicEnabled = prefs[Keys.ACT_MUSIC] ?: true,
                messagesEnabled = prefs[Keys.ACT_MESSAGES] ?: true,
                downloadsEnabled = prefs[Keys.ACT_DOWNLOADS] ?: true,
                deliveryEnabled = prefs[Keys.ACT_DELIVERY] ?: true,
                rideEnabled = prefs[Keys.ACT_RIDE] ?: true,
                sportsEnabled = prefs[Keys.ACT_SPORTS] ?: true,
                callsEnabled = prefs[Keys.ACT_CALLS] ?: true,
                timersEnabled = prefs[Keys.ACT_TIMERS] ?: true,
                navigationEnabled = prefs[Keys.ACT_NAVIGATION] ?: true
            ),
            appFilterMode = filterMode,
            selectedPackages = prefs[Keys.SELECTED_PACKAGES] ?: emptySet(),
            blockedPackages = prefs[Keys.BLOCKED_PACKAGES] ?: emptySet()
        )
    }

    suspend fun updateEnabled(enabled: Boolean) {
        context.islandDataStore.edit { it[Keys.ENABLED] = enabled }
    }

    suspend fun updateCalibration(config: CalibrationConfig) {
        context.islandDataStore.edit {
            it[Keys.OFFSET_X] = config.offsetXdp
            it[Keys.OFFSET_Y] = config.offsetYdp
            it[Keys.WIDTH_DP] = config.widthDp
            it[Keys.HEIGHT_DP] = config.heightDp
            it[Keys.AUTO_DETECT] = config.autoDetectCutout
        }
    }

    suspend fun resetCalibration(defaultWidthDp: Float = 104f, defaultHeightDp: Float = 32f) {
        context.islandDataStore.edit {
            it[Keys.OFFSET_X] = 0f
            it[Keys.OFFSET_Y] = 0f
            it[Keys.WIDTH_DP] = defaultWidthDp
            it[Keys.HEIGHT_DP] = defaultHeightDp
            it[Keys.AUTO_DETECT] = true
        }
    }

    suspend fun updatePreset(preset: AnimationPreset) {
        context.islandDataStore.edit { it[Keys.PRESET] = preset.name }
    }

    suspend fun updateGooey(enabled: Boolean) {
        context.islandDataStore.edit { it[Keys.GOOEY] = enabled }
    }

    suspend fun updateHaptics(enabled: Boolean) {
        context.islandDataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun updateAutoHideFullscreen(enabled: Boolean) {
        context.islandDataStore.edit { it[Keys.AUTO_HIDE_FULLSCREEN] = enabled }
    }

    suspend fun updateAutoHideLandscape(enabled: Boolean) {
        context.islandDataStore.edit { it[Keys.AUTO_HIDE_LANDSCAPE] = enabled }
    }

    suspend fun updateShowIdlePill(enabled: Boolean) {
        context.islandDataStore.edit { it[Keys.SHOW_IDLE_PILL] = enabled }
    }

    suspend fun updateHighRefreshRate(enabled: Boolean) {
        context.islandDataStore.edit { it[Keys.HIGH_REFRESH_RATE] = enabled }
    }

    suspend fun updateActivityToggles(toggles: ActivityToggles) {
        context.islandDataStore.edit {
            it[Keys.ACT_MUSIC] = toggles.musicEnabled
            it[Keys.ACT_MESSAGES] = toggles.messagesEnabled
            it[Keys.ACT_DOWNLOADS] = toggles.downloadsEnabled
            it[Keys.ACT_DELIVERY] = toggles.deliveryEnabled
            it[Keys.ACT_RIDE] = toggles.rideEnabled
            it[Keys.ACT_SPORTS] = toggles.sportsEnabled
            it[Keys.ACT_CALLS] = toggles.callsEnabled
            it[Keys.ACT_TIMERS] = toggles.timersEnabled
            it[Keys.ACT_NAVIGATION] = toggles.navigationEnabled
        }
    }

    suspend fun updateAppFilterMode(mode: AppFilterMode) {
        context.islandDataStore.edit { it[Keys.APP_FILTER_MODE] = mode.name }
    }

    suspend fun togglePackageInFilter(pkg: String, mode: AppFilterMode) {
        context.islandDataStore.edit { prefs ->
            val key = if (mode == AppFilterMode.ONLY_SELECTED) Keys.SELECTED_PACKAGES else Keys.BLOCKED_PACKAGES
            val current = prefs[key]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(pkg)) current.remove(pkg)
            prefs[key] = current
        }
    }
}
