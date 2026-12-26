package com.evstigneev.intervaltimer

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate

val Context.isNight: Boolean
    get() = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
        Configuration.UI_MODE_NIGHT_YES

class TempoApp : Application() {
    private val preferences by lazy { getSharedPreferences("appearance", MODE_PRIVATE) }

    override fun onCreate() {
        super.onCreate()
        val mode = preferences.getInt("theme", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        AppCompatDelegate.setDefaultNightMode(mode)
    }

    fun selectTheme(night: Boolean) {
        val mode = if (night) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        preferences.edit().putInt("theme", mode).apply()
        AppCompatDelegate.setDefaultNightMode(mode)
    }
}
