package com.nile.dynamicisland

import android.app.Application
import com.nile.dynamicisland.core.haptics.IslandHaptics
import com.nile.dynamicisland.core.prefs.SettingsRepository

class DynamicIslandApp : Application() {
    lateinit var settingsRepository: SettingsRepository
        private set

    lateinit var haptics: IslandHaptics
        private set

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SettingsRepository(this)
        haptics = IslandHaptics(this)
    }
}
