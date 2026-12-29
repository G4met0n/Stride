package com.meatproxy.habittracker.features.widgets.action

import android.content.Context
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.meatproxy.habittracker.features.widgets.data.WidgetDataLoader
import com.meatproxy.habittracker.features.widgets.ui.CombinedAgendaWidget
import com.meatproxy.habittracker.features.widgets.ui.MediumHabitWidget
import com.meatproxy.habittracker.features.widgets.ui.MultiHabitWidget
import com.meatproxy.habittracker.features.widgets.ui.QuickAddWidget
import com.meatproxy.habittracker.features.widgets.ui.SmallHabitWidget
import com.meatproxy.habittracker.features.widgets.ui.TodayTasksWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Interactive tap-to-complete Glance ActionCallback for Boolean habits.
 */
class ToggleHabitWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val habitId = parameters[KEY_HABIT_ID] ?: return
        val ep = WidgetDataLoader.entryPoint(context)
        val habit = ep.habitRepository().getHabitById(habitId) ?: return
        val todayEpoch = ep.dateProvider().today().toEpochDay()
        ep.habitRepository().toggleOrIncrement(habit, todayEpoch)
        WidgetUpdateHelper.refreshAllWidgets(context)
    }

    companion object {
        val KEY_HABIT_ID = ActionParameters.Key<String>("habit_id")
        val WIDGET_REFRESH_NONCE_KEY = longPreferencesKey("widget_refresh_nonce")
    }
}

/**
 * Interactive tap-to-complete Glance ActionCallback for Tasks.
 */
class ToggleTaskWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val taskId = parameters[KEY_TASK_ID] ?: return
        val ep = WidgetDataLoader.entryPoint(context)
        val task = ep.taskRepository().observeActiveTasks().first().firstOrNull { it.id == taskId } ?: return
        ep.taskRepository().toggleCompleted(task)
        WidgetUpdateHelper.refreshAllWidgets(context)
    }

    companion object {
        val KEY_TASK_ID = ActionParameters.Key<String>("task_id")
    }
}

/**
 * Forces immediate, non-cancellable, non-coalesced RemoteViews updates for every active Glance widget instance
 * by bumping each widget's Preferences state nonce before calling `widget.update(...)`.
 */
object WidgetUpdateHelper {
    suspend fun refreshAllWidgets(context: Context) = withContext(NonCancellable + Dispatchers.IO) {
        val appContext = context.applicationContext
        val nonce = System.nanoTime()
        refreshWidgetClass(appContext, SmallHabitWidget(), nonce)
        refreshWidgetClass(appContext, MediumHabitWidget(), nonce)
        refreshWidgetClass(appContext, MultiHabitWidget(), nonce)
        refreshWidgetClass(appContext, TodayTasksWidget(), nonce)
        refreshWidgetClass(appContext, CombinedAgendaWidget(), nonce)
        refreshWidgetClass(appContext, QuickAddWidget(), nonce)
    }

    private suspend fun <T : GlanceAppWidget> refreshWidgetClass(
        context: Context,
        widget: T,
        nonce: Long,
    ) {
        runCatching {
            val manager = GlanceAppWidgetManager(context)
            val ids = manager.getGlanceIds(widget::class.java)
            ids.forEach { glanceId ->
                updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                    prefs.toMutablePreferences().apply {
                        this[ToggleHabitWidgetAction.WIDGET_REFRESH_NONCE_KEY] = nonce
                    }
                }
                widget.update(context, glanceId)
            }
        }
    }
}
