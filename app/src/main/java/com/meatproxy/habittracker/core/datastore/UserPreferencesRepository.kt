package com.meatproxy.habittracker.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.meatproxy.habittracker.core.designsystem.theme.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import javax.inject.Inject
import javax.inject.Singleton

private val Context.userPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "stride_user_preferences",
)

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
    val showYesterdayQuickToggle: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val dailyCheckInReminderEnabled: Boolean = false,
    val dailyCheckInMinutesOfDay: Int = 20 * 60, // 20:00
    val autoBackupEnabled: Boolean = true,
)

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FIRST_DAY_OF_WEEK = intPreferencesKey("first_day_of_week")
        val SHOW_YESTERDAY_TOGGLE = booleanPreferencesKey("show_yesterday_toggle")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val DAILY_CHECKIN_ENABLED = booleanPreferencesKey("daily_checkin_enabled")
        val DAILY_CHECKIN_MINUTES = intPreferencesKey("daily_checkin_minutes")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
    }

    val preferences: Flow<UserPreferences> = context.userPrefsDataStore.data.map { prefs ->
        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            firstDayOfWeek = prefs[Keys.FIRST_DAY_OF_WEEK]
                ?.let { runCatching { DayOfWeek.of(it) }.getOrNull() }
                ?: DayOfWeek.MONDAY,
            showYesterdayQuickToggle = prefs[Keys.SHOW_YESTERDAY_TOGGLE] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            dailyCheckInReminderEnabled = prefs[Keys.DAILY_CHECKIN_ENABLED] ?: false,
            dailyCheckInMinutesOfDay = prefs[Keys.DAILY_CHECKIN_MINUTES] ?: (20 * 60),
            autoBackupEnabled = prefs[Keys.AUTO_BACKUP_ENABLED] ?: true,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.userPrefsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
        com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(context)
    }

    suspend fun setFirstDayOfWeek(day: DayOfWeek) {
        context.userPrefsDataStore.edit { it[Keys.FIRST_DAY_OF_WEEK] = day.value }
        com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(context)
    }

    suspend fun setShowYesterdayQuickToggle(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.SHOW_YESTERDAY_TOGGLE] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setDailyCheckInReminder(enabled: Boolean, minutesOfDay: Int) {
        context.userPrefsDataStore.edit {
            it[Keys.DAILY_CHECKIN_ENABLED] = enabled
            it[Keys.DAILY_CHECKIN_MINUTES] = minutesOfDay
        }
    }

    suspend fun setAutoBackupEnabled(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.AUTO_BACKUP_ENABLED] = enabled }
    }
}
