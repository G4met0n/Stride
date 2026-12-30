package com.meatproxy.habittracker.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.meatproxy.habittracker.core.designsystem.theme.ThemeMode
import com.meatproxy.habittracker.core.domain.model.AgendaTimePresets
import com.meatproxy.habittracker.core.domain.model.ColorPhasePreset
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
    val displayDensity: com.meatproxy.habittracker.core.designsystem.theme.DisplayDensity =
        com.meatproxy.habittracker.core.designsystem.theme.DisplayDensity.COMFORTABLE,
    val firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
    val dayRolloverHour: Int = com.meatproxy.habittracker.core.domain.time.LogicalDay.MIN_ROLLOVER_HOUR,
    val showYesterdayQuickToggle: Boolean = true,
    val autoCollapseCompleted: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val dailyCheckInReminderEnabled: Boolean = false,
    val dailyCheckInMinutesOfDay: Int = 20 * 60, // 20:00
    val autoBackupEnabled: Boolean = true,
    val discreetNotifications: Boolean = false,
    val agendaTimePresets: AgendaTimePresets = AgendaTimePresets(),
    val colorPhasePreset: ColorPhasePreset = ColorPhasePreset.CLASSIC_RED_GREEN,
    val applyColorPhaseToAtLeast: Boolean = false,
    val autoUpdateCheckEnabled: Boolean = false,
    val includePreReleases: Boolean = false,
    val lastUpdateCheckEpochMs: Long = 0L,
    val availableUpdateVersion: String? = null,
    val skippedUpdateVersion: String? = null,
)

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DISPLAY_DENSITY = stringPreferencesKey("display_density")
        val FIRST_DAY_OF_WEEK = intPreferencesKey("first_day_of_week")
        val DAY_ROLLOVER_HOUR = intPreferencesKey("day_rollover_hour")
        val SHOW_YESTERDAY_TOGGLE = booleanPreferencesKey("show_yesterday_toggle")
        val AUTO_COLLAPSE_COMPLETED = booleanPreferencesKey("auto_collapse_completed")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val DAILY_CHECKIN_ENABLED = booleanPreferencesKey("daily_checkin_enabled")
        val DAILY_CHECKIN_MINUTES = intPreferencesKey("daily_checkin_minutes")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val DISCREET_NOTIFICATIONS = booleanPreferencesKey("discreet_notifications")
        val AGENDA_MORNING_MINUTES = intPreferencesKey("agenda_morning_minutes")
        val AGENDA_AFTERNOON_MINUTES = intPreferencesKey("agenda_afternoon_minutes")
        val AGENDA_EVENING_MINUTES = intPreferencesKey("agenda_evening_minutes")
        val AGENDA_NIGHT_MINUTES = intPreferencesKey("agenda_night_minutes")
        val COLOR_PHASE_PRESET = stringPreferencesKey("color_phase_preset")
        val APPLY_COLOR_PHASE_TO_AT_LEAST = booleanPreferencesKey("apply_color_phase_to_at_least")
        val AUTO_UPDATE_CHECK_ENABLED = booleanPreferencesKey("auto_update_check_enabled")
        val INCLUDE_PRE_RELEASES = booleanPreferencesKey("include_pre_releases")
        val LAST_UPDATE_CHECK_EPOCH_MS = longPreferencesKey("last_update_check_epoch_ms")
        val AVAILABLE_UPDATE_VERSION = stringPreferencesKey("available_update_version")
        val SKIPPED_UPDATE_VERSION = stringPreferencesKey("skipped_update_version")
    }

    private val syncPrefs = context.getSharedPreferences(SYNC_PREFS_NAME, Context.MODE_PRIVATE)
    private val cachedRolloverHour = java.util.concurrent.atomic.AtomicInteger(
        com.meatproxy.habittracker.core.domain.time.LogicalDay.clampRolloverHour(
            syncPrefs.getInt(SYNC_KEY_ROLLOVER_HOUR, 0),
        ),
    )

    fun currentDayRolloverHour(): Int = cachedRolloverHour.get()

    val preferences: Flow<UserPreferences> = context.userPrefsDataStore.data.map { prefs ->
        val rollover = com.meatproxy.habittracker.core.domain.time.LogicalDay.clampRolloverHour(
            prefs[Keys.DAY_ROLLOVER_HOUR] ?: cachedRolloverHour.get(),
        )
        if (cachedRolloverHour.get() != rollover) {
            cachedRolloverHour.set(rollover)
            syncPrefs.edit().putInt(SYNC_KEY_ROLLOVER_HOUR, rollover).apply()
        }
        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            displayDensity = prefs[Keys.DISPLAY_DENSITY]
                ?.let { runCatching { com.meatproxy.habittracker.core.designsystem.theme.DisplayDensity.valueOf(it) }.getOrNull() }
                ?: com.meatproxy.habittracker.core.designsystem.theme.DisplayDensity.COMFORTABLE,
            firstDayOfWeek = prefs[Keys.FIRST_DAY_OF_WEEK]
                ?.let { runCatching { DayOfWeek.of(it) }.getOrNull() }
                ?: DayOfWeek.MONDAY,
            dayRolloverHour = rollover,
            showYesterdayQuickToggle = prefs[Keys.SHOW_YESTERDAY_TOGGLE] ?: true,
            autoCollapseCompleted = prefs[Keys.AUTO_COLLAPSE_COMPLETED] ?: false,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            dailyCheckInReminderEnabled = prefs[Keys.DAILY_CHECKIN_ENABLED] ?: false,
            dailyCheckInMinutesOfDay = prefs[Keys.DAILY_CHECKIN_MINUTES] ?: (20 * 60),
            autoBackupEnabled = prefs[Keys.AUTO_BACKUP_ENABLED] ?: true,
            discreetNotifications = prefs[Keys.DISCREET_NOTIFICATIONS] ?: false,
            agendaTimePresets = AgendaTimePresets(
                morningMinutes = (prefs[Keys.AGENDA_MORNING_MINUTES] ?: AgendaTimePresets.DEFAULT_MORNING_MINUTES).coerceIn(0, 23 * 60 + 59),
                afternoonMinutes = (prefs[Keys.AGENDA_AFTERNOON_MINUTES] ?: AgendaTimePresets.DEFAULT_AFTERNOON_MINUTES).coerceIn(0, 23 * 60 + 59),
                eveningMinutes = (prefs[Keys.AGENDA_EVENING_MINUTES] ?: AgendaTimePresets.DEFAULT_EVENING_MINUTES).coerceIn(0, 23 * 60 + 59),
                nightMinutes = (prefs[Keys.AGENDA_NIGHT_MINUTES] ?: AgendaTimePresets.DEFAULT_NIGHT_MINUTES).coerceIn(0, 23 * 60 + 59),
            ),
            colorPhasePreset = prefs[Keys.COLOR_PHASE_PRESET]
                ?.let { runCatching { ColorPhasePreset.valueOf(it) }.getOrNull() }
                ?: ColorPhasePreset.CLASSIC_RED_GREEN,
            applyColorPhaseToAtLeast = prefs[Keys.APPLY_COLOR_PHASE_TO_AT_LEAST] ?: false,
            autoUpdateCheckEnabled = prefs[Keys.AUTO_UPDATE_CHECK_ENABLED] ?: false,
            includePreReleases = prefs[Keys.INCLUDE_PRE_RELEASES] ?: false,
            lastUpdateCheckEpochMs = prefs[Keys.LAST_UPDATE_CHECK_EPOCH_MS] ?: 0L,
            availableUpdateVersion = prefs[Keys.AVAILABLE_UPDATE_VERSION]?.takeIf { it.isNotBlank() },
            skippedUpdateVersion = prefs[Keys.SKIPPED_UPDATE_VERSION]?.takeIf { it.isNotBlank() },
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.userPrefsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
        com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(context)
    }

    suspend fun setDisplayDensity(density: com.meatproxy.habittracker.core.designsystem.theme.DisplayDensity) {
        context.userPrefsDataStore.edit { it[Keys.DISPLAY_DENSITY] = density.name }
    }

    suspend fun setAutoCollapseCompleted(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.AUTO_COLLAPSE_COMPLETED] = enabled }
    }

    suspend fun setDiscreetNotifications(enabled: Boolean) {
        syncPrefs.edit().putBoolean(SYNC_KEY_DISCREET_NOTIFICATIONS, enabled).apply()
        context.userPrefsDataStore.edit { it[Keys.DISCREET_NOTIFICATIONS] = enabled }
    }

    suspend fun setFirstDayOfWeek(day: DayOfWeek) {
        context.userPrefsDataStore.edit { it[Keys.FIRST_DAY_OF_WEEK] = day.value }
        com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(context)
    }

    suspend fun setDayRolloverHour(hour: Int) {
        val clamped = com.meatproxy.habittracker.core.domain.time.LogicalDay.clampRolloverHour(hour)
        cachedRolloverHour.set(clamped)
        syncPrefs.edit().putInt(SYNC_KEY_ROLLOVER_HOUR, clamped).apply()
        context.userPrefsDataStore.edit { it[Keys.DAY_ROLLOVER_HOUR] = clamped }
        com.meatproxy.habittracker.features.widgets.receiver.WidgetMidnightRefreshReceiver.scheduleNextMidnight(
            context = context,
            rolloverHour = clamped,
        )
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

    suspend fun setAgendaTimePresets(presets: AgendaTimePresets) {
        context.userPrefsDataStore.edit {
            it[Keys.AGENDA_MORNING_MINUTES] = presets.morningMinutes.coerceIn(0, 23 * 60 + 59)
            it[Keys.AGENDA_AFTERNOON_MINUTES] = presets.afternoonMinutes.coerceIn(0, 23 * 60 + 59)
            it[Keys.AGENDA_EVENING_MINUTES] = presets.eveningMinutes.coerceIn(0, 23 * 60 + 59)
            it[Keys.AGENDA_NIGHT_MINUTES] = presets.nightMinutes.coerceIn(0, 23 * 60 + 59)
        }
    }

    suspend fun setColorPhasePreset(preset: ColorPhasePreset) {
        context.userPrefsDataStore.edit { it[Keys.COLOR_PHASE_PRESET] = preset.name }
        com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(context)
    }

    suspend fun setApplyColorPhaseToAtLeast(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.APPLY_COLOR_PHASE_TO_AT_LEAST] = enabled }
        com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(context)
    }

    suspend fun setAutoUpdateCheckEnabled(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.AUTO_UPDATE_CHECK_ENABLED] = enabled }
    }

    suspend fun setIncludePreReleases(enabled: Boolean) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.INCLUDE_PRE_RELEASES] = enabled
            if (!enabled) {
                val avail = prefs[Keys.AVAILABLE_UPDATE_VERSION]
                val isCachedPre = avail != null &&
                    com.meatproxy.habittracker.features.updater.domain.SemanticVersion.parse(avail)?.preRelease != null
                if (isCachedPre) {
                    prefs.remove(Keys.AVAILABLE_UPDATE_VERSION)
                }
            }
        }
    }

    suspend fun recordUpdateCheckResult(checkedAtEpochMs: Long, availableVersion: String?) {
        context.userPrefsDataStore.edit {
            it[Keys.LAST_UPDATE_CHECK_EPOCH_MS] = checkedAtEpochMs
            if (availableVersion.isNullOrBlank()) {
                it.remove(Keys.AVAILABLE_UPDATE_VERSION)
            } else {
                it[Keys.AVAILABLE_UPDATE_VERSION] = availableVersion
            }
        }
    }

    suspend fun setSkippedUpdateVersion(version: String?) {
        context.userPrefsDataStore.edit {
            if (version.isNullOrBlank()) {
                it.remove(Keys.SKIPPED_UPDATE_VERSION)
            } else {
                it[Keys.SKIPPED_UPDATE_VERSION] = version
            }
        }
    }

    companion object {
        private const val SYNC_PREFS_NAME = "stride_sync_time_prefs"
        private const val SYNC_KEY_ROLLOVER_HOUR = "day_rollover_hour"
        private const val SYNC_KEY_DISCREET_NOTIFICATIONS = "discreet_notifications"

        fun readRolloverHourSync(context: Context): Int =
            com.meatproxy.habittracker.core.domain.time.LogicalDay.clampRolloverHour(
                context.getSharedPreferences(SYNC_PREFS_NAME, Context.MODE_PRIVATE)
                    .getInt(SYNC_KEY_ROLLOVER_HOUR, 0),
            )

        fun readDiscreetNotificationsSync(context: Context): Boolean =
            context.getSharedPreferences(SYNC_PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(SYNC_KEY_DISCREET_NOTIFICATIONS, false)
    }
}
