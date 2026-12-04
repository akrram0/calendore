package com.cal.app.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek

private val Context.displayDataStore: DataStore<Preferences> by preferencesDataStore(name = "display_settings")

enum class WeekStartDay(val label: String, val dayOfWeek: DayOfWeek) {
    MONDAY("Monday", DayOfWeek.MONDAY),
    SUNDAY("Sunday", DayOfWeek.SUNDAY),
    SATURDAY("Saturday", DayOfWeek.SATURDAY)
}

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    AUTO("Auto")
}

data class DisplaySettings(
    val onboardingCompleted: Boolean = false,
    val isGoogleConnected: Boolean = false,
    val weekStartDay: WeekStartDay = WeekStartDay.MONDAY,
    val showHijriDates: Boolean = true,
    val showWeekNumbers: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.LIGHT
)

class DisplaySettingsRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val GOOGLE_CONNECTED = booleanPreferencesKey("google_connected")
        val WEEK_START_DAY = stringPreferencesKey("week_start_day")
        val SHOW_HIJRI_DATES = booleanPreferencesKey("show_hijri_dates")
        val SHOW_WEEK_NUMBERS = booleanPreferencesKey("show_week_numbers")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val settings: Flow<DisplaySettings> = context.displayDataStore.data.map { prefs ->
        DisplaySettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            isGoogleConnected = prefs[Keys.GOOGLE_CONNECTED] ?: false,
            weekStartDay = prefs[Keys.WEEK_START_DAY]
                ?.let { runCatching { WeekStartDay.valueOf(it) }.getOrNull() }
                ?: WeekStartDay.MONDAY,
            showHijriDates = prefs[Keys.SHOW_HIJRI_DATES] ?: true,
            showWeekNumbers = prefs[Keys.SHOW_WEEK_NUMBERS] ?: false,
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.LIGHT
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.displayDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setGoogleConnected(connected: Boolean) {
        context.displayDataStore.edit { it[Keys.GOOGLE_CONNECTED] = connected }
    }

    suspend fun setWeekStartDay(day: WeekStartDay) {
        context.displayDataStore.edit { it[Keys.WEEK_START_DAY] = day.name }
    }

    suspend fun setShowHijriDates(show: Boolean) {
        context.displayDataStore.edit { it[Keys.SHOW_HIJRI_DATES] = show }
    }

    suspend fun setShowWeekNumbers(show: Boolean) {
        context.displayDataStore.edit { it[Keys.SHOW_WEEK_NUMBERS] = show }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.displayDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }
}
