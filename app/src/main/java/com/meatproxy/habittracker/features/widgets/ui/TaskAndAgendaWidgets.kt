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
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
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
import com.meatproxy.habittracker.core.domain.model.TaskItem
import com.meatproxy.habittracker.core.domain.model.TaskPriority
import com.meatproxy.habittracker.features.widgets.action.ToggleHabitWidgetAction
import com.meatproxy.habittracker.features.widgets.action.ToggleTaskWidgetAction
import com.meatproxy.habittracker.features.widgets.data.WidgetConfig
import com.meatproxy.habittracker.features.widgets.data.WidgetConfigStore
import com.meatproxy.habittracker.features.widgets.data.WidgetDataLoader
import com.meatproxy.habittracker.features.widgets.data.WidgetHabitSnapshot
import com.meatproxy.habittracker.features.widgets.data.WidgetThemeColors
import kotlinx.coroutines.flow.first

/**
 * Today's Tasks Widget (default 4x3, resizable down to 2x2 square):
 * Uses the unified clean rounded-card aesthetic and follows the active App Theme (or per-widget override).
 */
class TodayTasksWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val initialConfig = WidgetConfigStore.load(context, appWidgetId)
        val initial = WidgetDataLoader.observeTodayTasks(context, initialConfig.themeMode).first()
        provideContent {
            val prefs = currentState<Preferences>()
            val nonce = prefs[ToggleHabitWidgetAction.WIDGET_REFRESH_NONCE_KEY] ?: 0L
            val config = remember(nonce) { WidgetConfigStore.load(context, appWidgetId) }
            val flow = remember(nonce, config.themeMode) {
                WidgetDataLoader.observeTodayTasks(context, config.themeMode)
            }
            val (tasks, overdueCount, theme) = flow.collectAsState(initial = initial).value
            val isNarrow = LocalSize.current.width < 200.dp
            TodayTasksWidgetContent(context, tasks, overdueCount, config, theme, isNarrow)
        }
    }
}

@Composable
private fun WidgetTaskRowCard(
    context: Context,
    task: TaskItem,
    theme: WidgetThemeColors,
    showDetails: Boolean,
    showIndicator: Boolean,
    isNarrow: Boolean,
) {
    val openTasksIntent = Intent(context, MainActivity::class.java).apply {
        action = MainActivity.ACTION_OPEN_TASKS
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val rowBg = Color(theme.surface)
    val textPrimary = ColorProvider(Color(if (task.isDone) theme.textMuted else theme.textPrimary))
    val textMuted = ColorProvider(Color(theme.textMuted))
    val accent = Color(theme.accent)

    val rowPadH = if (isNarrow) 8.dp else 10.dp
    val rowPadV = if (isNarrow) 6.dp else 8.dp
    val btnSize = if (isNarrow) 26.dp else 30.dp

    Column(modifier = GlanceModifier.fillMaxWidth().padding(bottom = if (isNarrow) 5.dp else 6.dp)) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .cornerRadius(12.dp)
                .background(rowBg)
                .padding(horizontal = rowPadH, vertical = rowPadV),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartActivity(openTasksIntent)),
            ) {
                Text(
                    text = task.title,
                    style = TextStyle(
                        color = textPrimary,
                        fontWeight = FontWeight.Medium,
                        fontSize = if (isNarrow) 12.sp else 13.sp,
                    ),
                    maxLines = 1,
                )
                if (showDetails) {
                    val subParts = buildList {
                        if (task.priority != TaskPriority.P4) add(task.priority.label)
                        task.dueMinutesOfDay?.let { mins -> add("%02d:%02d".format(mins / 60, mins % 60)) }
                    }
                    if (subParts.isNotEmpty()) {
                        Text(
                            text = subParts.joinToString(" · "),
                            style = TextStyle(color = textMuted, fontSize = 10.sp),
                            maxLines = 1,
                        )
                    }
                }
            }

            if (showIndicator) {
                Spacer(GlanceModifier.width(if (isNarrow) 6.dp else 8.dp))
                Box(
                    modifier = GlanceModifier
                        .size(btnSize)
                        .cornerRadius(9.dp)
                        .background(if (task.isDone) accent else accent.copy(alpha = 0.22f))
                        .clickable(
                            actionRunCallback<ToggleTaskWidgetAction>(
                                actionParametersOf(ToggleTaskWidgetAction.KEY_TASK_ID to task.id),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (task.isDone) "✓" else "",
                        style = TextStyle(
                            color = ColorProvider(Color.White),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun TodayTasksWidgetContent(
    context: Context,
    tasks: List<TaskItem>,
    overdueCount: Int,
    config: WidgetConfig,
    theme: WidgetThemeColors,
    isNarrow: Boolean,
) {
    val openTasksIntent = Intent(context, MainActivity::class.java).apply {
        action = MainActivity.ACTION_OPEN_TASKS
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val quickAddIntent = Intent(context, MainActivity::class.java).apply {
        action = MainActivity.ACTION_QUICK_ADD
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val outerPad = if (isNarrow) 10.dp else 12.dp
    val doneCount = tasks.count { it.isDone }
    val visibleTasks = tasks.filter { !it.isDone }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(22.dp)
            .background(Color(theme.background))
            .padding(outerPad),
    ) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(actionStartActivity(openTasksIntent)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = when {
                    isNarrow -> "Tasks"
                    overdueCount > 0 -> "Tasks · $overdueCount late"
                    else -> "Today's Tasks"
                },
                style = TextStyle(
                    color = ColorProvider(Color(theme.textPrimary)),
                    fontSize = if (isNarrow) 13.sp else 15.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight(),
            )
            Text(
                text = "$doneCount/${tasks.size}",
                style = TextStyle(color = ColorProvider(Color(theme.textMuted)), fontSize = 11.sp),
                maxLines = 1,
            )
            Spacer(GlanceModifier.width(6.dp))
            Box(
                modifier = GlanceModifier
                    .size(24.dp)
                    .background(Color(theme.accent))
                    .cornerRadius(8.dp)
                    .clickable(actionStartActivity(quickAddIntent)),
                contentAlignment = Alignment.Center,
            ) {
                Text("+", style = TextStyle(color = ColorProvider(Color.White), fontSize = 14.sp, fontWeight = FontWeight.Bold))
            }
        }
        Spacer(GlanceModifier.height(if (isNarrow) 6.dp else 8.dp))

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
        } else if (visibleTasks.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .clickable(actionStartActivity(openTasksIntent)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (isNarrow) "All done ✓" else "All done for today ✓",
                    style = TextStyle(color = ColorProvider(Color(theme.textMuted)), fontSize = 12.sp),
                )
            }
        } else {
            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                items(visibleTasks, itemId = { it.id.hashCode().toLong() }) { task ->
                    WidgetTaskRowCard(
                        context = context,
                        task = task,
                        theme = theme,
                        showDetails = config.showDescription,
                        showIndicator = config.showCompletionIndicator,
                        isNarrow = isNarrow,
                    )
                }
            }
        }
    }
}

/**
 * Combined Today Agenda Widget (default 4x3, resizable down to 2x2 square):
 * Uses the unified clean rounded-card aesthetic (matching MultiHabitWidget) with full App Theme support.
 */
class CombinedAgendaWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val initialConfig = WidgetConfigStore.load(context, appWidgetId)
        val initial = WidgetDataLoader.observeCombinedAgenda(context, initialConfig.themeMode).first()
        provideContent {
            val prefs = currentState<Preferences>()
            val nonce = prefs[ToggleHabitWidgetAction.WIDGET_REFRESH_NONCE_KEY] ?: 0L
            val config = remember(nonce) { WidgetConfigStore.load(context, appWidgetId) }
            val flow = remember(nonce, config.themeMode) {
                WidgetDataLoader.observeCombinedAgenda(context, config.themeMode)
            }
            val (habits, tasks, theme) = flow.collectAsState(initial = initial).value
            val isNarrow = LocalSize.current.width < 200.dp
            CombinedAgendaWidgetContent(context, habits, tasks, config, theme, isNarrow)
        }
    }
}

@Composable
private fun CombinedAgendaWidgetContent(
    context: Context,
    habits: List<WidgetHabitSnapshot>,
    tasks: List<TaskItem>,
    config: WidgetConfig,
    theme: WidgetThemeColors,
    isNarrow: Boolean,
) {
    val openTodayIntent = Intent(context, MainActivity::class.java).apply {
        action = MainActivity.ACTION_OPEN_TODAY
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val quickAddIntent = Intent(context, MainActivity::class.java).apply {
        action = MainActivity.ACTION_QUICK_ADD
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val outerPad = if (isNarrow) 10.dp else 12.dp
    val totalCount = habits.size + tasks.size
    val doneCount = habits.count {
        (it.isCompletedToday ||
            (it.habit.type.isNumeric && it.habit.requireExactInput && it.habit.completeWhenValueLogged && it.isTodayLogged)) &&
            !it.isTodayRelapse
    } + tasks.count { it.isDone }
    val visibleHabits = habits.filterNot {
        it.habit.shouldHideFromListWidget(
            isFulfilled = it.isCompletedToday,
            isRelapse = it.isTodayRelapse,
            hasLoggedCompletion = it.isTodayLogged,
        )
    }
    val visibleTasks = tasks.filter { !it.isDone }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(22.dp)
            .background(Color(theme.background))
            .padding(outerPad),
    ) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(actionStartActivity(openTodayIntent)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Today",
                style = TextStyle(
                    color = ColorProvider(Color(theme.textPrimary)),
                    fontSize = if (isNarrow) 14.sp else 15.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight(),
            )
            Text(
                text = "$doneCount/$totalCount",
                style = TextStyle(color = ColorProvider(Color(theme.textMuted)), fontSize = 12.sp),
                maxLines = 1,
            )
            Spacer(GlanceModifier.width(6.dp))
            Box(
                modifier = GlanceModifier
                    .size(24.dp)
                    .background(Color(theme.accent))
                    .cornerRadius(8.dp)
                    .clickable(actionStartActivity(quickAddIntent)),
                contentAlignment = Alignment.Center,
            ) {
                Text("+", style = TextStyle(color = ColorProvider(Color.White), fontSize = 14.sp, fontWeight = FontWeight.Bold))
            }
        }
        Spacer(GlanceModifier.height(if (isNarrow) 6.dp else 8.dp))

        if (habits.isEmpty() && tasks.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .clickable(actionStartActivity(openTodayIntent)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "All clear for today",
                    style = TextStyle(color = ColorProvider(Color(theme.textMuted)), fontSize = 12.sp),
                )
            }
        } else if (visibleHabits.isEmpty() && visibleTasks.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .clickable(actionStartActivity(openTodayIntent)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (isNarrow) "All done ✓" else "All done for today ✓",
                    style = TextStyle(color = ColorProvider(Color(theme.textMuted)), fontSize = 12.sp),
                )
            }
        } else {
            val showSectionLabels = visibleHabits.isNotEmpty() && visibleTasks.isNotEmpty()
            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                if (visibleHabits.isNotEmpty()) {
                    if (showSectionLabels) {
                        item(itemId = -1L) {
                            Text(
                                text = "HABITS",
                                style = TextStyle(
                                    color = ColorProvider(Color(theme.textMuted)),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                modifier = GlanceModifier.padding(bottom = 4.dp),
                            )
                        }
                    }
                    items(visibleHabits, itemId = { ("h-" + it.habit.id).hashCode().toLong() }) { snap ->
                        WidgetHabitRowCard(
                            context = context,
                            item = snap,
                            theme = theme,
                            showSubtitle = config.showDescription,
                            showIndicator = config.showCompletionIndicator,
                            isNarrow = isNarrow,
                        )
                    }
                }

                if (visibleTasks.isNotEmpty()) {
                    if (showSectionLabels) {
                        item(itemId = -2L) {
                            Text(
                                text = "TASKS",
                                style = TextStyle(
                                    color = ColorProvider(Color(theme.textMuted)),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                modifier = GlanceModifier.padding(top = 4.dp, bottom = 4.dp),
                            )
                        }
                    }
                    items(visibleTasks, itemId = { ("t-" + it.id).hashCode().toLong() }) { task ->
                        WidgetTaskRowCard(
                            context = context,
                            task = task,
                            theme = theme,
                            showDetails = config.showDescription,
                            showIndicator = config.showCompletionIndicator,
                            isNarrow = isNarrow,
                        )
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
        val initialAppTheme = WidgetDataLoader.observeAppThemeMode(context).first()
        provideContent {
            val appTheme by remember { WidgetDataLoader.observeAppThemeMode(context) }
                .collectAsState(initial = initialAppTheme)
            val theme = remember(appTheme) { WidgetDataLoader.resolveThemeColors(context, appTheme) }
            val quickAddIntent = Intent(context, MainActivity::class.java).apply {
                action = MainActivity.ACTION_QUICK_ADD
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .appWidgetBackground()
                    .cornerRadius(18.dp)
                    .background(Color(theme.background))
                    .padding(10.dp)
                    .clickable(actionStartActivity(quickAddIntent)),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = GlanceModifier
                            .size(28.dp)
                            .background(Color(theme.accent))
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
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { WidgetConfigStore.delete(context, it) }
    }
}

class CombinedAgendaWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CombinedAgendaWidget()
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { WidgetConfigStore.delete(context, it) }
    }
}

class QuickAddWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickAddWidget()
}
