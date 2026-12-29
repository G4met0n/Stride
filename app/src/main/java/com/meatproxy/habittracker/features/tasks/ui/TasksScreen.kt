package com.meatproxy.habittracker.features.tasks.ui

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meatproxy.habittracker.core.designsystem.components.StrideHaptics
import com.meatproxy.habittracker.core.designsystem.components.SwipeActionRow
import com.meatproxy.habittracker.core.designsystem.palette.HabitColorPalette
import com.meatproxy.habittracker.core.designsystem.theme.StrideThemeTokens
import com.meatproxy.habittracker.core.domain.model.RecurrenceAnchor
import com.meatproxy.habittracker.core.domain.model.ScheduleType
import com.meatproxy.habittracker.core.domain.model.TaskItem
import com.meatproxy.habittracker.core.domain.model.TaskPriority
import com.meatproxy.habittracker.features.common.domain.SubItemOrganizer
import com.meatproxy.habittracker.features.tasks.domain.TaskGroupBy
import com.meatproxy.habittracker.features.tasks.domain.TaskSortBy
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TasksScreen(
    onEditTaskRequest: ((TaskRowUiModel) -> Unit)? = null,
    onStartFocusForTask: ((TaskItem) -> Unit)? = null,
    viewModel: TasksViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strideColors = StrideThemeTokens.colors
    val spacing = StrideThemeTokens.spacing
    val view = LocalView.current
    val dateFormatter = remember { DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()) }

    var editingRow by remember { mutableStateOf<TaskRowUiModel?>(null) }
    var expandedTaskIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var overdueExpanded by remember { mutableStateOf(false) }
    var completedExpanded by remember { mutableStateOf(!state.autoCollapseCompleted) }
    var inboxDraft by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        // Filter strip: All / Inbox / Projects
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "filter-all") {
                FilterChip(
                    selected = state.selectedFilter == TaskFilter.All,
                    onClick = { viewModel.selectFilter(TaskFilter.All) },
                    label = { Text("All") },
                )
            }
            item(key = "filter-inbox") {
                val inboxLabel = if (state.inboxCount > 0) "Inbox (${state.inboxCount})" else "Inbox"
                FilterChip(
                    selected = state.selectedFilter == TaskFilter.Inbox,
                    onClick = { viewModel.selectFilter(TaskFilter.Inbox) },
                    label = { Text(inboxLabel) },
                )
            }
            items(state.tags, key = { "tag-${it.id}" }) { tag ->
                FilterChip(
                    selected = (state.selectedFilter as? TaskFilter.ByTag)?.tagId == tag.id,
                    onClick = { viewModel.selectFilter(TaskFilter.ByTag(tag.id)) },
                    label = { Text("#${tag.name}") },
                )
            }
        }

        // Group & Sort strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            item(key = "group-cycle") {
                val nextGroup = TaskGroupBy.entries[(state.groupBy.ordinal + 1) % TaskGroupBy.entries.size]
                AssistChip(
                    onClick = { viewModel.setGroupBy(nextGroup) },
                    label = { Text("Group: ${state.groupBy.label}", style = MaterialTheme.typography.labelSmall) },
                )
            }
            item(key = "sort-cycle") {
                val nextSort = TaskSortBy.entries[(state.sortBy.ordinal + 1) % TaskSortBy.entries.size]
                AssistChip(
                    onClick = { viewModel.setSortBy(nextSort) },
                    label = { Text("Sort: ${state.sortBy.label}", style = MaterialTheme.typography.labelSmall) },
                )
            }
        }

        // Zero-friction Inbox quick capture bar
        if (state.selectedFilter == TaskFilter.Inbox) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = inboxDraft,
                    onValueChange = { inboxDraft = it },
                    placeholder = { Text("Capture to Inbox...") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (inboxDraft.isNotBlank()) {
                                viewModel.quickCaptureInbox(inboxDraft)
                                inboxDraft = ""
                            }
                        },
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(
                    enabled = inboxDraft.isNotBlank(),
                    onClick = {
                        viewModel.quickCaptureInbox(inboxDraft)
                        inboxDraft = ""
                    },
                    shape = RoundedCornerShape(12.dp),
                ) { Text("Add") }
            }
        }

        val isEmpty = state.openSections.isEmpty() && state.overdueTasks.isEmpty() && state.completedTasks.isEmpty()
        if (isEmpty) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (state.selectedFilter == TaskFilter.Inbox) "Inbox Zero" else "No tasks here",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (state.selectedFilter == TaskFilter.Inbox) {
                            "Unscheduled tasks land here for quick triage."
                        } else {
                            "Tap + to quick-add a task (#tag, !1, tomorrow 5pm) or open the full editor."
                        },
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
                // Collapsible Smart Overdue Queue
                if (state.overdueTasks.isNotEmpty() && state.selectedFilter != TaskFilter.Inbox) {
                    item(key = "overdue-banner") {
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
                                    contentDescription = "Toggle overdue queue",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }

                    if (overdueExpanded) {
                        items(state.overdueTasks, key = { "overdue-${it.task.id}" }) { row ->
                            TaskRowCard(
                                row = row,
                                today = state.today,
                                dateFormatter = dateFormatter,
                                isInboxFilter = false,
                                isExpanded = row.task.id in expandedTaskIds,
                                onClick = { if (onEditTaskRequest != null) onEditTaskRequest(row) else editingRow = row },
                                onToggleTask = {
                                    if (state.hapticsEnabled) StrideHaptics.performCheckIn(view)
                                    viewModel.toggleTask(row.task)
                                },
                                onDeferTomorrow = {
                                    if (state.hapticsEnabled) StrideHaptics.performTick(view)
                                    viewModel.triageToTomorrow(row.task)
                                },
                                onToggleExpand = {
                                    expandedTaskIds = if (row.task.id in expandedTaskIds) expandedTaskIds - row.task.id else expandedTaskIds + row.task.id
                                },
                                onToggleSubItem = { subId, done ->
                                    if (state.hapticsEnabled) StrideHaptics.performTick(view)
                                    viewModel.toggleSubItem(subId, done)
                                },
                                onTriageToday = { viewModel.triageToToday(row.task) },
                                onTriageTomorrow = { viewModel.triageToTomorrow(row.task) },
                                onStartFocus = onStartFocusForTask?.let { cb -> { cb(row.task) } },
                            )
                        }
                    }
                }

                // Grouped Open Sections
                state.openSections.forEach { section ->
                    if (state.groupBy != TaskGroupBy.NONE) {
                        item(key = "sec-${section.key}") {
                            Text(
                                text = "${section.title} (${section.items.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = strideColors.mutedText,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                    items(section.items, key = { it.task.id }) { row ->
                        TaskRowCard(
                            row = row,
                            today = state.today,
                            dateFormatter = dateFormatter,
                            isInboxFilter = state.selectedFilter == TaskFilter.Inbox,
                            isExpanded = row.task.id in expandedTaskIds,
                            onClick = { if (onEditTaskRequest != null) onEditTaskRequest(row) else editingRow = row },
                            onToggleTask = {
                                if (state.hapticsEnabled) StrideHaptics.performCheckIn(view)
                                viewModel.toggleTask(row.task)
                            },
                            onDeferTomorrow = {
                                if (state.hapticsEnabled) StrideHaptics.performTick(view)
                                viewModel.triageToTomorrow(row.task)
                            },
                            onToggleExpand = {
                                expandedTaskIds = if (row.task.id in expandedTaskIds) expandedTaskIds - row.task.id else expandedTaskIds + row.task.id
                            },
                            onToggleSubItem = { subId, done ->
                                if (state.hapticsEnabled) StrideHaptics.performTick(view)
                                viewModel.toggleSubItem(subId, done)
                            },
                            onTriageToday = { viewModel.triageToToday(row.task) },
                            onTriageTomorrow = { viewModel.triageToTomorrow(row.task) },
                            onStartFocus = onStartFocusForTask?.let { cb -> { cb(row.task) } },
                        )
                    }
                }

                // Collapsible Completed section
                if (state.completedTasks.isNotEmpty()) {
                    item(key = "completed-header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { completedExpanded = !completedExpanded }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Completed (${state.completedTasks.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = strideColors.mutedText,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = if (completedExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = "Toggle completed tasks",
                                tint = strideColors.mutedText,
                            )
                        }
                    }
                    if (completedExpanded) {
                        items(state.completedTasks, key = { "done-${it.task.id}" }) { row ->
                            TaskRowCard(
                                row = row,
                                today = state.today,
                                dateFormatter = dateFormatter,
                                isInboxFilter = false,
                                isExpanded = row.task.id in expandedTaskIds,
                                onClick = { if (onEditTaskRequest != null) onEditTaskRequest(row) else editingRow = row },
                                onToggleTask = { viewModel.toggleTask(row.task) },
                                onDeferTomorrow = { viewModel.triageToTomorrow(row.task) },
                                onToggleExpand = {
                                    expandedTaskIds = if (row.task.id in expandedTaskIds) expandedTaskIds - row.task.id else expandedTaskIds + row.task.id
                                },
                                onToggleSubItem = { subId, done -> viewModel.toggleSubItem(subId, done) },
                                onTriageToday = { viewModel.triageToToday(row.task) },
                                onTriageTomorrow = { viewModel.triageToTomorrow(row.task) },
                                onStartFocus = null,
                            )
                        }
                    }
                }
            }
        }
    }

    editingRow?.let { target ->
        TaskEditorSheet(
            existingTask = target.task,
            existingTagIds = target.tagIds,
            existingSubItems = target.subItems,
            tags = state.tags,
            today = state.today,
            onSave = viewModel::saveTask,
            onArchiveToggle = { viewModel.setTaskArchived(it.id, !it.isArchived) },
            onDelete = viewModel::deleteTask,
            onCreateTag = { viewModel.createTag(it) },
            onDismiss = { editingRow = null },
        )
    }
}

@Composable
private fun TaskRowCard(
    row: TaskRowUiModel,
    today: LocalDate,
    dateFormatter: DateTimeFormatter,
    isInboxFilter: Boolean,
    isExpanded: Boolean,
    onClick: () -> Unit,
    onToggleTask: () -> Unit,
    onDeferTomorrow: () -> Unit,
    onToggleExpand: () -> Unit,
    onToggleSubItem: (String, Boolean) -> Unit,
    onTriageToday: () -> Unit,
    onTriageTomorrow: () -> Unit,
    onStartFocus: (() -> Unit)?,
) {
    val strideColors = StrideThemeTokens.colors
    val spacing = StrideThemeTokens.spacing
    val task = row.task
    val isOverdue = !task.isDone && task.dueEpochDay != null && task.dueEpochDay < today.toEpochDay()
    val priorityColor = priorityColorFor(task.priority, strideColors.mutedText)

    SwipeActionRow(
        onSwipeRight = onToggleTask,
        onSwipeLeft = onDeferTomorrow,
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
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.cardPaddingHorizontal, vertical = spacing.cardPaddingVertical),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = task.isDone,
                        onCheckedChange = { onToggleTask() },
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
                        val metaParts = buildList {
                            if (task.priority != TaskPriority.P4) add(task.priority.label)
                            task.dueEpochDay?.let { epoch ->
                                val d = LocalDate.ofEpochDay(epoch)
                                val dayText = when (epoch) {
                                    today.toEpochDay() -> "Today"
                                    today.plusDays(1).toEpochDay() -> "Tomorrow"
                                    else -> d.format(dateFormatter)
                                }
                                val timeText = task.dueMinutesOfDay?.let { mins ->
                                    " %02d:%02d".format(mins / 60, mins % 60)
                                }.orEmpty()
                                add(dayText + timeText)
                            }
                            repeatBadgeText(task)?.let { add(it) }
                            if (!row.subItemProgress.isEmpty) {
                                add("${row.subItemProgress.completed}/${row.subItemProgress.total} steps")
                            }
                        }
                        if (metaParts.isNotEmpty()) {
                            Text(
                                text = metaParts.joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isOverdue) MaterialTheme.colorScheme.error else priorityColor,
                            )
                        }
                    }
                    if (onStartFocus != null && !task.isDone) {
                        IconButton(onClick = onStartFocus, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Focus on task",
                                tint = strideColors.mutedText,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    if (!row.subItemProgress.isEmpty) {
                        IconButton(onClick = onToggleExpand, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = "Toggle subtasks",
                                tint = strideColors.mutedText,
                            )
                        }
                    }
                }

                if (isInboxFilter && task.isInbox) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 52.dp, end = 12.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AssistChip(
                            onClick = onTriageToday,
                            label = { Text("Today", style = MaterialTheme.typography.labelSmall) },
                        )
                        AssistChip(
                            onClick = onTriageTomorrow,
                            label = { Text("Tomorrow", style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }

                if (isExpanded && row.subItems.isNotEmpty()) {
                    val orderedSubs = remember(row.subItems) { SubItemOrganizer.flattenOrdered(row.subItems) }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 24.dp, end = 12.dp, bottom = 8.dp),
                    ) {
                        orderedSubs.forEach { entry ->
                            val sub = entry.item
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = if (entry.depth > 0) 20.dp else 0.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = sub.isCompleted,
                                    onCheckedChange = { onToggleSubItem(sub.id, sub.isCompleted) },
                                )
                                Text(
                                    text = sub.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    textDecoration = if (sub.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                    color = if (sub.isCompleted) strideColors.mutedText else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun repeatBadgeText(task: TaskItem): String? {
    val type = task.recurrenceType ?: return null
    val base = when (type) {
        ScheduleType.DAILY -> "Daily"
        ScheduleType.SPECIFIC_WEEKDAYS -> "Weekdays"
        ScheduleType.EVERY_N_DAYS -> "Every ${task.recurrenceInterval.coerceAtLeast(1)}d"
        ScheduleType.TIMES_PER_WEEK -> "Weekly"
        ScheduleType.TIMES_PER_MONTH -> "Monthly"
    }
    return if (task.recurrenceAnchor == RecurrenceAnchor.AFTER_COMPLETION) "↻ $base (after)" else "↻ $base"
}

private fun priorityColorFor(priority: TaskPriority, muted: Color): Color = when (priority) {
    TaskPriority.P1 -> Color(0xFFEF4444)
    TaskPriority.P2 -> Color(0xFFF59E0B)
    TaskPriority.P3 -> Color(0xFF3B82F6)
    TaskPriority.P4 -> muted
}
