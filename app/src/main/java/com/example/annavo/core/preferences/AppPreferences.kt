package com.example.annavo.core.preferences

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppPreferences @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _darkModeEnabled = MutableStateFlow(prefs.getBoolean(KEY_DARK_MODE, false))
    val darkModeEnabled: StateFlow<Boolean> = _darkModeEnabled.asStateFlow()

    private val _notificationsEnabled = MutableStateFlow(prefs.getBoolean(KEY_NOTIFICATIONS, true))
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    private val _dailyRecipeEnabled = MutableStateFlow(prefs.getBoolean(KEY_DAILY_RECIPE, true))
    val dailyRecipeEnabled: StateFlow<Boolean> = _dailyRecipeEnabled.asStateFlow()

    private val _timerAlertsEnabled = MutableStateFlow(prefs.getBoolean(KEY_TIMER_ALERTS, true))
    val timerAlertsEnabled: StateFlow<Boolean> = _timerAlertsEnabled.asStateFlow()

    fun setBoolean(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
        when (key) {
            KEY_DARK_MODE -> _darkModeEnabled.value = value
            KEY_NOTIFICATIONS -> _notificationsEnabled.value = value
            KEY_DAILY_RECIPE -> _dailyRecipeEnabled.value = value
            KEY_TIMER_ALERTS -> _timerAlertsEnabled.value = value
        }
    }

    companion object {
        const val PREFS_NAME = "annavo_settings"
        const val KEY_DARK_MODE = "dark_mode"
        const val KEY_NOTIFICATIONS = "notifications"
        const val KEY_DAILY_RECIPE = "daily_recipe"
        const val KEY_TIMER_ALERTS = "timer_alerts"
    }
}
