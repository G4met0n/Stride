package com.meatproxy.habittracker.features.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meatproxy.habittracker.core.designsystem.components.HabitIconBadge
import com.meatproxy.habittracker.core.designsystem.components.StrideHaptics
import com.meatproxy.habittracker.core.designsystem.components.SwipeActionRow
import com.meatproxy.habittracker.core.designsystem.components.SwipeEditIcon
import com.meatproxy.habittracker.core.designsystem.palette.HabitColorPalette
import com.meatproxy.habittracker.core.designsystem.theme.StrideThemeTokens
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitType
import com.meatproxy.habittracker.core.domain.model.TaskItem
import com.meatproxy.habittracker.core.domain.model.TaskPriority
import com.meatproxy.habittracker.features.agenda.domain.AgendaItemUi
import com.meatproxy.habittracker.features.habits.ui.components.NumericLogDialog
import com.meatproxy.habittracker.features.habits.ui.components.formatNumber
import com.meatproxy.habittracker.features.tasks.ui.TaskRowUiModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Unified "Today" Command Center:
 * Cleanly separates daily Habits (grouped by time of day) from Tasks due today,
 * with a collapsible Overdue queue kept strictly inside the Tasks section.
 */
@Composable
fun TodayScreen(
    onOpenHabitDetail: (Habit) -> Unit,
    onEditTask: (TaskRowUiModel) -> Unit,
    onStartFocusForHabit: ((Habit) -> Unit)? = null,
    onStartFocusForTask: ((TaskItem) -> Unit)? = null,
    viewModel: TodayViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strideColors = StrideThemeTokens.colors
    val spacing = StrideThemeTokens.spacing
    val view = LocalView.current

    val headerFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()) }
    val shortDateFormatter = remember { DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()) }

    var numericTarget by remember { mutableStateOf<AgendaItemUi?>(null) }
    var overdueExpanded by remember { mutableStateOf(false) }
    var completedHabitsExpanded by remember { mutableStateOf(false) }
    var completedTasksExpanded by remember { mutableStateOf(!state.autoCollapseCompleted) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Logical Day Navigator Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = viewModel::previousDay) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous day")
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { viewModel.jumpToToday() },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val title = when (state.selectedDate) {
                    state.today -> "Today · ${state.selectedDate.format(headerFormatter)}"
                    state.today.minusDays(1) -> "Yesterday · ${state.selectedDate.format(headerFormatter)}"
                    else -> state.selectedDate.format(headerFormatter)
                }
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Habits ${state.habitsCompletedCount}/${state.habitsTotalCount} · Tasks ${state.todayOpenTasks.size} open",
                    style = MaterialTheme.typography.labelSmall,
                    color = strideColors.mutedText,
                )
            }
            IconButton(
                onClick = viewModel::nextDay,
                enabled = state.selectedDate.isBefore(state.today),
            ) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next day")
            }
        }

        val hasAnyHabits = state.habitSections.isNotEmpty() || state.completedHabitSections.isNotEmpty()
        val hasAnyTasks = state.overdueTasks.isNotEmpty() || state.todayOpenTasks.isNotEmpty() || state.todayCompletedTasks.isNotEmpty()

        if (!hasAnyHabits && !hasAnyTasks) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Clear Day", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Tap + to quick-add a task or create a daily habit.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = strideColors.mutedText,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(spacing.listItemGap),
            ) {
                // === SECTION 1: HABITS ===
                if (hasAnyHabits) {
                    item(key = "section-habits-header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "HABITS",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${state.habitsCompletedCount}/${state.habitsTotalCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = strideColors.mutedText,
                            )
                        }
                    }

                    state.habitSections.forEach { section ->
                        item(key = "habit-period-${section.period.name}") {
                            Text(
                                text = section.period.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = strideColors.mutedText,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                        items(section.items, key = { "today-habit-${it.habit.id}" }) { item ->
                            TodayHabitCard(
                                item = item,
                                hapticsEnabled = state.hapticsEnabled,
                                onClick = { onOpenHabitDetail(item.habit) },
                                onToggle = {
                                    if (item.habit.type == HabitType.MEASURABLE ||
                                        item.habit.type == HabitType.DURATION ||
                                        (item.habit.type == HabitType.QUIT && item.habit.dailyCap != null)
                                    ) {
                                        numericTarget = item
                                    } else {
                                        if (state.hapticsEnabled) StrideHaptics.performCheckIn(view)
                                        viewModel.toggleHabit(item.habit)
                                    }
                                },
                                onStep = { delta ->
                                    if (state.hapticsEnabled) StrideHaptics.performTick(view)
                                    viewModel.stepHabitNumeric(item.habit, item.currentValue, delta)
                                },
                                onOpenNumeric = { numericTarget = item },
                                onToggleChecklist = { subId, done ->
                                    if (state.hapticsEnabled) StrideHaptics.performTick(view)
                                    viewModel.toggleChecklistItem(subId, done)
                                },
                                onStartFocus = onStartFocusForHabit?.let { cb -> { cb(item.habit) } },
                            )
                        }
                    }

                    if (state.completedHabitSections.isNotEmpty()) {
                        val doneCount = state.completedHabitSections.sumOf { it.items.size }
                        item(key = "collapsed-habits-toggle") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { completedHabitsExpanded = !completedHabitsExpanded }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Completed habits ($doneCount)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = strideColors.mutedText,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = if (completedHabitsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = "Toggle completed habits",
                                    tint = strideColors.mutedText,
                                )
                            }
                        }
                        if (completedHabitsExpanded) {
                            val allDone = state.completedHabitSections.flatMap { it.items }
                            items(allDone, key = { "today-done-habit-${it.habit.id}" }) { item ->
                                TodayHabitCard(
                                    item = item,
                                    hapticsEnabled = state.hapticsEnabled,
                                    onClick = { onOpenHabitDetail(item.habit) },
                                    onToggle = {
                                        if (item.habit.type == HabitType.MEASURABLE ||
                                            item.habit.type == HabitType.DURATION ||
                                            (item.habit.type == HabitType.QUIT && item.habit.dailyCap != null)
                                        ) {
                                            numericTarget = item
                                        } else {
                                            viewModel.toggleHabit(item.habit)
                                        }
                                    },
                                    onStep = { delta -> viewModel.stepHabitNumeric(item.habit, item.currentValue, delta) },
                                    onOpenNumeric = { numericTarget = item },
                                    onToggleChecklist = { subId, done -> viewModel.toggleChecklistItem(subId, done) },
                                    onStartFocus = onStartFocusForHabit?.let { cb -> { cb(item.habit) } },
                                )
                            }
                        }
                    }
                }

                // === SECTION 2: TASKS (clearly separated from Habits) ===
                item(key = "section-tasks-header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "TASKS",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${state.todayOpenTasks.size} due",
                            style = MaterialTheme.typography.labelSmall,
                            color = strideColors.mutedText,
                        )
                    }
                }

                // Collapsible Overdue queue at top of Tasks section ONLY
                if (state.overdueTasks.isNotEmpty()) {
                    item(key = "today-overdue-bar") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { overdueExpanded = !overdueExpanded }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${state.overdueTasks.size} Overdue",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = viewModel::moveAllOverdueToToday) {
                                    Text("Move to Today", style = MaterialTheme.typography.labelMedium)
                                }
                                TextButton(onClick = viewModel::deferAllOverdueToTomorrow) {
                                    Text("Defer", style = MaterialTheme.typography.labelMedium)
                                }
                                Icon(
                                    imageVector = if (overdueExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = "Expand overdue",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                    if (overdueExpanded) {
                        items(state.overdueTasks, key = { "today-ov-${it.task.id}" }) { row ->
                            TodayTaskRow(
                                row = row,
                                today = state.today,
                                shortDateFormatter = shortDateFormatter,
                                onClick = { onEditTask(row) },
                                onToggle = {
                                    if (state.hapticsEnabled) StrideHaptics.performCheckIn(view)
                                    viewModel.toggleTask(row.task)
                                },
                                onDefer = {
                                    if (state.hapticsEnabled) StrideHaptics.performTick(view)
                                    viewModel.deferTaskToTomorrow(row.task)
                                },
                                onStartFocus = onStartFocusForTask?.let { cb -> { cb(row.task) } },
                            )
                        }
                    }
                }

                if (state.todayOpenTasks.isEmpty() && state.todayCompletedTasks.isEmpty()) {
                    item(key = "no-tasks-today") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = strideColors.cardSurface,
                            border = BorderStroke(1.dp, strideColors.cardBorder),
                        ) {
                            Text(
                                text = "No tasks scheduled for this day.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = strideColors.mutedText,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }
                } else {
                    items(state.todayOpenTasks, key = { "today-task-${it.task.id}" }) { row ->
                        TodayTaskRow(
                            row = row,
                            today = state.today,
                            shortDateFormatter = shortDateFormatter,
                            onClick = { onEditTask(row) },
                            onToggle = {
                                if (state.hapticsEnabled) StrideHaptics.performCheckIn(view)
                                viewModel.toggleTask(row.task)
                            },
                            onDefer = {
                                if (state.hapticsEnabled) StrideHaptics.performTick(view)
                                viewModel.deferTaskToTomorrow(row.task)
                            },
                            onStartFocus = onStartFocusForTask?.let { cb -> { cb(row.task) } },
                        )
                    }

                    if (state.todayCompletedTasks.isNotEmpty()) {
                        item(key = "today-completed-tasks-toggle") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { completedTasksExpanded = !completedTasksExpanded }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Completed (${state.todayCompletedTasks.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = strideColors.mutedText,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = if (completedTasksExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = "Toggle completed tasks",
                                    tint = strideColors.mutedText,
                                )
                            }
                        }
                        if (completedTasksExpanded) {
                            items(state.todayCompletedTasks, key = { "today-done-task-${it.task.id}" }) { row ->
                                TodayTaskRow(
                                    row = row,
                                    today = state.today,
                                    shortDateFormatter = shortDateFormatter,
                                    onClick = { onEditTask(row) },
                                    onToggle = { viewModel.toggleTask(row.task) },
                                    onDefer = { viewModel.deferTaskToTomorrow(row.task) },
                                    onStartFocus = null,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    numericTarget?.let { target ->
        NumericLogDialog(
            habit = target.habit,
            currentValue = target.currentValue,
            hasExistingLog = target.hasLoggedCompletion,
            colorPhaseContext = state.colorPhaseContext,
            onConfirmValue = { viewModel.setHabitNumeric(target.habit, it) },
            onClearValue = { viewModel.clearHabitNumeric(target.habit) },
            onDismiss = { numericTarget = null },
        )
    }
}

@Composable
private fun TodayHabitCard(
    item: AgendaItemUi,
    hapticsEnabled: Boolean,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    onStep: (Double) -> Unit,
    onOpenNumeric: () -> Unit,
    onToggleChecklist: (String, Boolean) -> Unit,
    onStartFocus: (() -> Unit)?,
) {
    val strideColors = StrideThemeTokens.colors
    val spacing = StrideThemeTokens.spacing
    val accent = HabitColorPalette.fromKey(item.habit.colorKey)
    val isExactDoneOnLog = item.habit.type.isNumeric &&
        item.habit.requireExactInput &&
        item.habit.completeWhenValueLogged
    val isDone = ((isExactDoneOnLog && item.hasLoggedCompletion) || item.isCompleted) && !item.isRelapse

    SwipeActionRow(
        onSwipeRight = onToggle,
        onSwipeLeft = onClick,
        rightLabel = if (isDone) "Undo" else "Complete",
        leftLabel = "Details",
        leftIcon = SwipeEditIcon,
        rightColor = accent.primary,
        leftColor = MaterialTheme.colorScheme.secondary,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(14.dp),
            color = strideColors.cardSurface,
            border = BorderStroke(1.dp, strideColors.cardBorder),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.cardPaddingHorizontal, vertical = spacing.cardPaddingVertical),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HabitIconBadge(
                        iconType = item.habit.iconType,
                        iconValue = item.habit.iconValue,
                        accentColor = accent.primary,
                        size = 34.dp,
                        cornerRadius = 9.dp,
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                        androidx.compose.foundation.layout.FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            val isActiveAtMost = item.habit.type.isNumeric &&
                                item.habit.targetMode == com.meatproxy.habittracker.core.domain.model.TargetMode.AT_MOST &&
                                !isExactDoneOnLog
                            Text(
                                text = item.habit.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textDecoration = if (isDone && item.habit.type != HabitType.QUIT && !isActiveAtMost) {
                                    TextDecoration.LineThrough
                                } else {
                                    TextDecoration.None
                                },
                                color = if (isDone && item.habit.type != HabitType.QUIT && !isActiveAtMost) {
                                    strideColors.mutedText
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.align(Alignment.CenterVertically),
                            )
                            item.tags.take(3).forEach { tag ->
                                com.meatproxy.habittracker.core.designsystem.components.TagPillBadge(
                                    tag = tag,
                                    modifier = Modifier.align(Alignment.CenterVertically),
                                )
                            }
                            if (item.tags.size > 3) {
                                com.meatproxy.habittracker.core.designsystem.components.TagOverflowBadge(
                                    remainingCount = item.tags.size - 3,
                                    modifier = Modifier.align(Alignment.CenterVertically),
                                )
                            }
                        }
                        val stretchHit = com.meatproxy.habittracker.core.domain.engine.ScheduleEngine.isStretchMet(item.habit, item.currentValue)
                        val feedback = if (item.habit.type.isNumeric && (item.currentValue > 0.0 || item.habit.targetMode == com.meatproxy.habittracker.core.domain.model.TargetMode.AT_MOST)) {
                            com.meatproxy.habittracker.core.domain.engine.ColorPhaseEngine.evaluateFeedback(item.habit, item.currentValue)
                        } else {
                            null
                        }
                        val checklistSummary = if (item.checklistRows.isNotEmpty()) {
                            val doneSteps = item.checklistRows.count { it.isCompleted }
                            val totalSteps = item.checklistRows.size
                            if (item.habit.syncChecklistWithCompletion) {
                                "$doneSteps/$totalSteps steps · linked"
                            } else {
                                "$doneSteps/$totalSteps steps"
                            }
                        } else {
                            null
                        }
                        val baseSubtitle = when {
                            item.isFreeDay -> "Off-schedule day"
                            item.habit.type.isNumeric -> {
                                val targetStr = when (item.habit.targetMode) {
                                    com.meatproxy.habittracker.core.domain.model.TargetMode.AT_MOST -> "≤${formatNumber(item.habit.targetValue)}"
                                    else -> formatNumber(item.habit.targetValue)
                                }
                                val base = "${formatNumber(item.currentValue)} / $targetStr ${item.habit.unit}".trim()
                                when {
                                    stretchHit -> "$base · ★ Stretch"
                                    feedback != null && item.habit.targetMode != com.meatproxy.habittracker.core.domain.model.TargetMode.AT_LEAST ->
                                        "$base · ${feedback.label}"
                                    else -> base
                                }
                            }
                            item.habit.type == HabitType.QUIT -> {
                                val cap = item.habit.dailyCap
                                when {
                                    item.isRelapse -> "Cap exceeded / Relapse"
                                    cap != null -> "${formatNumber(item.currentValue)} / ${formatNumber(cap)} ${item.habit.unit} · Clean".trim()
                                    else -> "Clean today"
                                }
                            }
                            else -> if (isDone) "Completed" else "Pending"
                        }
                        val subtitle = if (checklistSummary != null) {
                            "$baseSubtitle · $checklistSummary"
                        } else {
                            baseSubtitle
                        }
                        val subtitleColor = when {
                            item.isRelapse -> strideColors.relapseColor
                            feedback?.grade == com.meatproxy.habittracker.core.domain.engine.NumericEvaluationGrade.BAD ->
                                MaterialTheme.colorScheme.error
                            feedback?.grade == com.meatproxy.habittracker.core.domain.engine.NumericEvaluationGrade.WARNING ->
                                Color(0xFFD97706)
                            else -> strideColors.mutedText
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = subtitleColor,
                        )
                    }

                    if (onStartFocus != null && item.habit.timerEnabled && item.habit.type != HabitType.QUIT) {
                        IconButton(onClick = onStartFocus, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Start focus timer",
                                tint = strideColors.mutedText,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    if (item.habit.type.isNumeric && item.habit.requireExactInput) {
                        val hasVal = item.currentValue > 0.0 ||
                            item.habit.targetMode == com.meatproxy.habittracker.core.domain.model.TargetMode.AT_MOST
                        OutlinedButton(
                            onClick = onOpenNumeric,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = if (hasVal) {
                                    "${formatNumber(item.currentValue)}${item.habit.unit.trim().let { if (it.isEmpty()) "" else " $it" }}"
                                } else {
                                    "Log"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isDone) accent.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    } else if (item.habit.type.isNumeric) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onStep(-1.0) },
                                enabled = item.currentValue > 0.0,
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrement", modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = formatNumber(item.currentValue),
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier
                                    .clickable(onClick = onOpenNumeric)
                                    .padding(horizontal = 4.dp),
                            )
                            IconButton(
                                onClick = { onStep(1.0) },
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increment", tint = accent.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = onToggle,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        ) {
                            val isNumericLogBtn = item.habit.type == HabitType.MEASURABLE ||
                                item.habit.type == HabitType.DURATION ||
                                (item.habit.type == HabitType.QUIT && item.habit.dailyCap != null)
                            if (isDone) {
                                Icon(Icons.Rounded.Check, contentDescription = "Completed", tint = accent.primary, modifier = Modifier.size(18.dp))
                            } else {
                                Text(
                                    text = if (isNumericLogBtn) "Log" else "Done",
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                }

                if (item.checklistRows.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    item.checklistRows.forEach { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 36.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = row.isCompleted,
                                onCheckedChange = { onToggleChecklist(row.item.id, row.isCompleted) },
                            )
                            Text(
                                text = row.item.title,
                                style = MaterialTheme.typography.bodySmall,
                                textDecoration = if (row.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (row.isCompleted) strideColors.mutedText else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayTaskRow(
    row: TaskRowUiModel,
    today: LocalDate,
    shortDateFormatter: DateTimeFormatter,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    onDefer: () -> Unit,
    onStartFocus: (() -> Unit)?,
) {
    val strideColors = StrideThemeTokens.colors
    val spacing = StrideThemeTokens.spacing
    val task = row.task
    val isOverdue = !task.isDone && task.dueEpochDay != null && task.dueEpochDay < today.toEpochDay()
    val pColor = when (task.priority) {
        TaskPriority.P1 -> Color(0xFFEF4444)
        TaskPriority.P2 -> Color(0xFFF59E0B)
        TaskPriority.P3 -> Color(0xFF3B82F6)
        TaskPriority.P4 -> strideColors.mutedText
    }

    SwipeActionRow(
        onSwipeRight = onToggle,
        onSwipeLeft = onDefer,
        rightLabel = if (task.isDone) "Reopen" else "Done",
        leftLabel = "Tomorrow",
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(14.dp),
            color = strideColors.cardSurface,
            border = BorderStroke(1.dp, strideColors.cardBorder),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.cardPaddingHorizontal, vertical = spacing.cardPaddingVertical),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = task.isDone,
                    onCheckedChange = { onToggle() },
                )
                Spacer(Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                    androidx.compose.foundation.layout.FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None,
                            color = if (task.isDone) strideColors.mutedText else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.align(Alignment.CenterVertically),
                        )
                        row.tags.take(3).forEach { tag ->
                            com.meatproxy.habittracker.core.designsystem.components.TagPillBadge(
                                tag = tag,
                                modifier = Modifier.align(Alignment.CenterVertically),
                            )
                        }
                        if (row.tags.size > 3) {
                            com.meatproxy.habittracker.core.designsystem.components.TagOverflowBadge(
                                remainingCount = row.tags.size - 3,
                                modifier = Modifier.align(Alignment.CenterVertically),
                            )
                        }
                    }
                    val meta = buildList {
                        if (task.priority != TaskPriority.P4) add(task.priority.label)
                        val dueEpoch = task.dueEpochDay
                        if (isOverdue && dueEpoch != null) {
                            add(LocalDate.ofEpochDay(dueEpoch).format(shortDateFormatter))
                        }
                        task.dueMinutesOfDay?.let { mins -> add("%02d:%02d".format(mins / 60, mins % 60)) }
                        if (!row.subItemProgress.isEmpty) {
                            add("${row.subItemProgress.completed}/${row.subItemProgress.total}")
                        }
                    }
                    if (meta.isNotEmpty()) {
                        Text(
                            text = meta.joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isOverdue) MaterialTheme.colorScheme.error else pColor,
                        )
                    }
                }
                if (onStartFocus != null && !task.isDone) {
                    IconButton(onClick = onStartFocus, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Focus on task",
                            tint = strideColors.mutedText,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}
