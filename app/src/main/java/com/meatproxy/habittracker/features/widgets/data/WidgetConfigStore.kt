package com.meatproxy.habittracker.features.widgets.data

import android.content.Context
import com.meatproxy.habittracker.core.designsystem.theme.ThemeMode

data class WidgetConfig(
    val habitId: String? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val showDescription: Boolean = true,
    val showCompletionIndicator: Boolean = true,
)

/**
 * Lightweight per-appWidgetId configuration store supporting independent theme overrides
 * (System / Light / Dark / Pure Black OLED) and visibility toggles.
 */
object WidgetConfigStore {
    private const val PREFS_NAME = "stride_widget_configs"

    fun save(context: Context, appWidgetId: Int, config: WidgetConfig) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString("habit_$appWidgetId", config.habitId)
            .putString("theme_$appWidgetId", config.themeMode.name)
            .putBoolean("desc_$appWidgetId", config.showDescription)
            .putBoolean("ind_$appWidgetId", config.showCompletionIndicator)
            .apply()
    }

    fun load(context: Context, appWidgetId: Int): WidgetConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val themeStr = prefs.getString("theme_$appWidgetId", ThemeMode.SYSTEM.name)
        val theme = runCatching { ThemeMode.valueOf(themeStr ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM)
        return WidgetConfig(
            habitId = prefs.getString("habit_$appWidgetId", null),
            themeMode = theme,
            showDescription = prefs.getBoolean("desc_$appWidgetId", true),
            showCompletionIndicator = prefs.getBoolean("ind_$appWidgetId", true),
        )
    }

    fun delete(context: Context, appWidgetId: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .remove("habit_$appWidgetId")
            .remove("theme_$appWidgetId")
            .remove("desc_$appWidgetId")
            .remove("ind_$appWidgetId")
            .apply()
    }
}
