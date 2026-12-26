package com.nile.dynamicisland.core.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nile.dynamicisland.core.model.AnimationPreset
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
    }

    val settingsFlow: Flow<IslandSettings> = context.islandDataStore.data.map { prefs ->
        val presetName = prefs[Keys.PRESET] ?: AnimationPreset.FLUID.name
        val preset = runCatching { AnimationPreset.valueOf(presetName) }.getOrDefault(AnimationPreset.FLUID)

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
            privacyDotEnabled = prefs[Keys.PRIVACY_DOT] ?: true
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
}
