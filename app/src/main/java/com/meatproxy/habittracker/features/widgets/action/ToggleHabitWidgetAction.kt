package com.meatproxy.habittracker.features.widgets.action

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.meatproxy.habittracker.features.widgets.data.WidgetDataLoader
import com.meatproxy.habittracker.features.widgets.ui.CombinedAgendaWidget
import com.meatproxy.habittracker.features.widgets.ui.CombinedAgendaWidgetReceiver
import com.meatproxy.habittracker.features.widgets.ui.MediumHabitWidget
import com.meatproxy.habittracker.features.widgets.ui.MediumHabitWidgetReceiver
import com.meatproxy.habittracker.features.widgets.ui.MultiHabitWidget
import com.meatproxy.habittracker.features.widgets.ui.MultiHabitWidgetReceiver
import com.meatproxy.habittracker.features.widgets.ui.QuickAddWidget
import com.meatproxy.habittracker.features.widgets.ui.QuickAddWidgetReceiver
import com.meatproxy.habittracker.features.widgets.ui.SmallHabitWidget
import com.meatproxy.habittracker.features.widgets.ui.SmallHabitWidgetReceiver
import com.meatproxy.habittracker.features.widgets.ui.TodayTasksWidget
import com.meatproxy.habittracker.features.widgets.ui.TodayTasksWidgetReceiver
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
 * Forces immediate, non-cancellable, non-coalesced RemoteViews updates for every active Glance widget instance.
 * Queries the OS [AppWidgetManager] by each widget's manifest [GlanceAppWidgetReceiver] class so a widget ID
 * can NEVER be updated by the wrong [GlanceAppWidget] class across R8 builds or Glance DataStore resets.
 */
object WidgetUpdateHelper {
    suspend fun refreshAllWidgets(context: Context) = withContext(NonCancellable + Dispatchers.IO) {
        val appContext = context.applicationContext
        val nonce = System.nanoTime()
        refreshWidgetReceiver(appContext, SmallHabitWidgetReceiver::class.java, SmallHabitWidget(), nonce)
        refreshWidgetReceiver(appContext, MediumHabitWidgetReceiver::class.java, MediumHabitWidget(), nonce)
        refreshWidgetReceiver(appContext, MultiHabitWidgetReceiver::class.java, MultiHabitWidget(), nonce)
        refreshWidgetReceiver(appContext, TodayTasksWidgetReceiver::class.java, TodayTasksWidget(), nonce)
        refreshWidgetReceiver(appContext, CombinedAgendaWidgetReceiver::class.java, CombinedAgendaWidget(), nonce)
        refreshWidgetReceiver(appContext, QuickAddWidgetReceiver::class.java, QuickAddWidget(), nonce)
    }

    private suspend fun <R : GlanceAppWidgetReceiver, W : GlanceAppWidget> refreshWidgetReceiver(
        context: Context,
        receiverClass: Class<R>,
        widget: W,
        nonce: Long,
    ) {
        runCatching {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(ComponentName(context, receiverClass))
            if (appWidgetIds.isEmpty()) return
            val glanceManager = GlanceAppWidgetManager(context)
            appWidgetIds.forEach { appWidgetId ->
                runCatching {
                    val glanceId = glanceManager.getGlanceIdBy(appWidgetId)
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
}
