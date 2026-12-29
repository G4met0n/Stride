package com.meatproxy.habittracker.features.widgets.ui

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.meatproxy.habittracker.MainActivity
import com.meatproxy.habittracker.core.domain.model.HabitType
import com.meatproxy.habittracker.core.domain.model.TaskItem
import com.meatproxy.habittracker.features.widgets.action.ToggleHabitWidgetAction
import com.meatproxy.habittracker.features.widgets.action.ToggleTaskWidgetAction
import com.meatproxy.habittracker.features.widgets.data.WidgetDataLoader
import com.meatproxy.habittracker.features.widgets.data.WidgetHabitSnapshot
import com.meatproxy.habittracker.features.widgets.data.WidgetThemeColors
import kotlinx.coroutines.flow.first

/**
 * Interactive Today's Tasks Glance Widget (due today + overdue count, tap checkbox to complete).
 */
class TodayTasksWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = WidgetDataLoader.observeTodayTasks(context).first()
        provideContent {
            val prefs = currentState<Preferences>()
            val nonce = prefs[ToggleHabitWidgetAction.WIDGET_REFRESH_NONCE_KEY] ?: 0L
            val flow = remember(nonce) { WidgetDataLoader.observeTodayTasks(context) }
            val (tasks, overdueCount, theme) = flow.collectAsState(initial = initial).value
            TodayTasksWidgetContent(context, tasks, overdueCount, theme)
        }
    }
}

@Composable
private fun TodayTasksWidgetContent(
    context: Context,
    tasks: List<TaskItem>,
    overdueCount: Int,
    theme: WidgetThemeColors,
) {
    val openTasksIntent = Intent(context, MainActivity::class.java).apply {
        action = MainActivity.ACTION_OPEN_TASKS
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val quickAddIntent = Intent(context, MainActivity::class.java).apply {
        action = MainActivity.ACTION_QUICK_ADD
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(Color(theme.background))
            .cornerRadius(18.dp)
            .padding(12.dp),
    ) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(actionStartActivity(openTasksIntent)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (overdueCount > 0) "Today's Tasks · $overdueCount overdue" else "Today's Tasks",
                style = TextStyle(color = ColorProvider(Color(theme.textPrimary)), fontSize = 13.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight(),
            )
            Box(
                modifier = GlanceModifier
                    .size(26.dp)
                    .background(Color(0xFF10B981))
                    .cornerRadius(8.dp)
                    .clickable(actionStartActivity(quickAddIntent)),
                contentAlignment = Alignment.Center,
            ) {
                Text("+", style = TextStyle(color = ColorProvider(Color.White), fontSize = 14.sp, fontWeight = FontWeight.Bold))
            }
        }
        Spacer(GlanceModifier.height(8.dp))

        if (tasks.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .clickable(actionStartActivity(openTasksIntent)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "All clear for today",
                    style = TextStyle(color = ColorProvider(Color(theme.textMuted)), fontSize = 12.sp),
                )
            }
        } else {
            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                items(tasks, itemId = { it.id.hashCode().toLong() }) { task ->
                    Box(modifier = GlanceModifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        Row(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .background(Color(theme.surface))
                                .cornerRadius(10.dp)
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .clickable(
                                    actionRunCallback<ToggleTaskWidgetAction>(
                                        actionParametersOf(ToggleTaskWidgetAction.KEY_TASK_ID to task.id),
                                    ),
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = GlanceModifier
                                    .size(18.dp)
                                    .background(if (task.isDone) Color(0xFF10B981) else Color(theme.emptyTile))
                                    .cornerRadius(5.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (task.isDone) {
                                    Text("✓", style = TextStyle(color = ColorProvider(Color.White), fontSize = 11.sp, fontWeight = FontWeight.Bold))
                                }
                            }
                            Spacer(GlanceModifier.width(8.dp))
                            Text(
                                text = task.title,
                                style = TextStyle(
                                    color = ColorProvider(Color(if (task.isDone) theme.textMuted else theme.textPrimary)),
                                    fontSize = 12.sp,
                                ),
                                maxLines = 1,
                                modifier = GlanceModifier.defaultWeight(),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Combined Today Agenda Widget showing ALL active Habits and today's Tasks in a scrollable list.
 */
class CombinedAgendaWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = WidgetDataLoader.observeCombinedAgenda(context).first()
        provideContent {
            val prefs = currentState<Preferences>()
            val nonce = prefs[ToggleHabitWidgetAction.WIDGET_REFRESH_NONCE_KEY] ?: 0L
            val flow = remember(nonce) { WidgetDataLoader.observeCombinedAgenda(context) }
            val (habits, tasks, theme) = flow.collectAsState(initial = initial).value
            CombinedAgendaWidgetContent(context, habits, tasks, theme)
        }
    }
}

@Composable
private fun CombinedAgendaWidgetContent(
    context: Context,
    habits: List<WidgetHabitSnapshot>,
    tasks: List<TaskItem>,
    theme: WidgetThemeColors,
) {
    val openTodayIntent = Intent(context, MainActivity::class.java).apply {
        action = MainActivity.ACTION_OPEN_TODAY
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val quickAddIntent = Intent(context, MainActivity::class.java).apply {
        action = MainActivity.ACTION_QUICK_ADD
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(Color(theme.background))
            .cornerRadius(18.dp)
            .padding(12.dp),
    ) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(actionStartActivity(openTodayIntent)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Today · ${habits.count { it.isCompletedToday }}/${habits.size} habits · ${tasks.count { !it.isDone }} tasks",
                style = TextStyle(color = ColorProvider(Color(theme.textPrimary)), fontSize = 12.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight(),
            )
            Spacer(GlanceModifier.width(6.dp))
            Box(
                modifier = GlanceModifier
                    .size(24.dp)
                    .background(Color(0xFF10B981))
                    .cornerRadius(7.dp)
                    .clickable(actionStartActivity(quickAddIntent)),
                contentAlignment = Alignment.Center,
            ) {
                Text("+", style = TextStyle(color = ColorProvider(Color.White), fontSize = 13.sp, fontWeight = FontWeight.Bold))
            }
        }
        Spacer(GlanceModifier.height(6.dp))

        if (habits.isEmpty() && tasks.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .clickable(actionStartActivity(openTodayIntent)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No habits or tasks for today",
                    style = TextStyle(color = ColorProvider(Color(theme.textMuted)), fontSize = 12.sp),
                )
            }
        } else {
            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                if (habits.isNotEmpty()) {
                    item(itemId = -1L) {
                        Text(
                            text = "HABITS",
                            style = TextStyle(color = ColorProvider(Color(theme.textMuted)), fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            modifier = GlanceModifier.padding(top = 2.dp, bottom = 2.dp),
                        )
                    }
                    items(habits, itemId = { ("h-" + it.habit.id).hashCode().toLong() }) { snap ->
                        val action = if (snap.habit.type == HabitType.BOOLEAN) {
                            actionRunCallback<ToggleHabitWidgetAction>(
                                actionParametersOf(ToggleHabitWidgetAction.KEY_HABIT_ID to snap.habit.id),
                            )
                        } else {
                            actionStartActivity(
                                Intent(context, WidgetQuickLogActivity::class.java).apply {
                                    putExtra(WidgetQuickLogActivity.EXTRA_HABIT_ID, snap.habit.id)
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                },
                            )
                        }
                        Box(modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp)) {
                            Row(
                                modifier = GlanceModifier
                                    .fillMaxWidth()
                                    .background(Color(theme.surface))
                                    .cornerRadius(8.dp)
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                                    .clickable(action),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = when {
                                        snap.isTodayRelapse -> "✕"
                                        snap.isCompletedToday -> "●"
                                        else -> "○"
                                    },
                                    style = TextStyle(
                                        color = ColorProvider(if (snap.isTodayRelapse) Color(0xFFEF4444) else Color(0xFF10B981)),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                                Spacer(GlanceModifier.width(6.dp))
                                Text(
                                    text = snap.habit.name,
                                    style = TextStyle(
                                        color = ColorProvider(Color(if (snap.isCompletedToday && !snap.isTodayRelapse) theme.textMuted else theme.textPrimary)),
                                        fontSize = 12.sp,
                                    ),
                                    maxLines = 1,
                                    modifier = GlanceModifier.defaultWeight(),
                                )
                            }
                        }
                    }
                }

                if (tasks.isNotEmpty()) {
                    item(itemId = -2L) {
                        Text(
                            text = "TASKS",
                            style = TextStyle(color = ColorProvider(Color(theme.textMuted)), fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            modifier = GlanceModifier.padding(top = 6.dp, bottom = 2.dp),
                        )
                    }
                    items(tasks, itemId = { ("t-" + it.id).hashCode().toLong() }) { task ->
                        Box(modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp)) {
                            Row(
                                modifier = GlanceModifier
                                    .fillMaxWidth()
                                    .background(Color(theme.surface))
                                    .cornerRadius(8.dp)
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                                    .clickable(
                                        actionRunCallback<ToggleTaskWidgetAction>(
                                            actionParametersOf(ToggleTaskWidgetAction.KEY_TASK_ID to task.id),
                                        ),
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (task.isDone) "☑" else "☐",
                                    style = TextStyle(color = ColorProvider(Color(0xFF3B82F6)), fontSize = 12.sp),
                                )
                                Spacer(GlanceModifier.width(6.dp))
                                Text(
                                    text = task.title,
                                    style = TextStyle(
                                        color = ColorProvider(Color(if (task.isDone) theme.textMuted else theme.textPrimary)),
                                        fontSize = 12.sp,
                                    ),
                                    maxLines = 1,
                                    modifier = GlanceModifier.defaultWeight(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact 2x1 / 1x1 Quick-Add Shortcut Widget launching directly into the inline Quick-Add sheet.
 */
class QuickAddWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val theme = WidgetDataLoader.loadTheme(context)
        provideContent {
            val quickAddIntent = Intent(context, MainActivity::class.java).apply {
                action = MainActivity.ACTION_QUICK_ADD
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(Color(theme.background))
                    .cornerRadius(16.dp)
                    .padding(10.dp)
                    .clickable(actionStartActivity(quickAddIntent)),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = GlanceModifier
                            .size(28.dp)
                            .background(Color(0xFF10B981))
                            .cornerRadius(9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("+", style = TextStyle(color = ColorProvider(Color.White), fontSize = 16.sp, fontWeight = FontWeight.Bold))
                    }
                    Spacer(GlanceModifier.width(8.dp))
                    Text(
                        text = "Quick Add",
                        style = TextStyle(color = ColorProvider(Color(theme.textPrimary)), fontSize = 13.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

class TodayTasksWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayTasksWidget()
}

class CombinedAgendaWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CombinedAgendaWidget()
}

class QuickAddWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickAddWidget()
}
