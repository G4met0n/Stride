package com.meatproxy.habittracker.features.tasks.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.meatproxy.habittracker.core.designsystem.theme.StrideThemeTokens
import com.meatproxy.habittracker.core.domain.model.Category
import com.meatproxy.habittracker.core.domain.model.TaskItem
import com.meatproxy.habittracker.core.domain.model.TaskPriority
import com.meatproxy.habittracker.features.common.ui.EditorSheetHeader
import com.meatproxy.habittracker.features.common.ui.UnsavedChangesDialog
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditorSheet(
    existingTask: TaskItem?,
    existingTagIds: Set<String>,
    existingSubItems: List<com.meatproxy.habittracker.core.domain.model.SubItem> = emptyList(),
    tags: List<Category>,
    today: LocalDate,
    agendaTimePresets: com.meatproxy.habittracker.core.domain.model.AgendaTimePresets =
        com.meatproxy.habittracker.core.domain.model.AgendaTimePresets(),
    onSave: (TaskItem, List<String>, List<com.meatproxy.habittracker.core.domain.model.SubItem>) -> Unit,
    onArchiveToggle: (TaskItem) -> Unit,
    onDelete: (TaskItem) -> Unit,
    onCreateTag: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val strideColors = StrideThemeTokens.colors
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()) }

    val initialTitle = existingTask?.title.orEmpty()
    val initialNotes = existingTask?.notes.orEmpty()
    val initialPriority = existingTask?.priority ?: TaskPriority.P4
    val initialDueEpochDay = existingTask?.dueEpochDay
    val initialDueMinutesOfDay = existingTask?.dueMinutesOfDay
    val initialRecurrenceType = existingTask?.recurrenceType
    val initialRecurrenceDaysMask = existingTask?.recurrenceDaysMask ?: com.meatproxy.habittracker.core.domain.model.Habit.ALL_DAYS_MASK
    val initialRecurrenceInterval = existingTask?.recurrenceInterval ?: 1
    val initialRecurrenceAnchor = existingTask?.recurrenceAnchor ?: com.meatproxy.habittracker.core.domain.model.RecurrenceAnchor.FIXED
    val initialReminderUrgency = existingTask?.reminderUrgency ?: com.meatproxy.habittracker.core.domain.model.ReminderUrgency.STANDARD

    var title by remember(existingTask?.id) { mutableStateOf(initialTitle) }
    var notes by remember(existingTask?.id) { mutableStateOf(initialNotes) }
    var priority by remember(existingTask?.id) { mutableStateOf(initialPriority) }
    var dueEpochDay by remember(existingTask?.id) { mutableStateOf(initialDueEpochDay) }
    var dueMinutesOfDay by remember(existingTask?.id) { mutableStateOf(initialDueMinutesOfDay) }
    var selectedTagIds by remember(existingTask?.id) { mutableStateOf(existingTagIds) }
    var subItems by remember(existingTask?.id) { mutableStateOf(existingSubItems) }
    var recurrenceType by remember(existingTask?.id) { mutableStateOf(initialRecurrenceType) }
    var recurrenceDaysMask by remember(existingTask?.id) { mutableStateOf(initialRecurrenceDaysMask) }
    var recurrenceInterval by remember(existingTask?.id) { mutableStateOf(initialRecurrenceInterval) }
    var recurrenceAnchor by remember(existingTask?.id) { mutableStateOf(initialRecurrenceAnchor) }
    var reminderUrgency by remember(existingTask?.id) { mutableStateOf(initialReminderUrgency) }
    var newTagName by remember { mutableStateOf("") }
    var showUnsavedDialog by remember { mutableStateOf(false) }

    val hasUnsavedChanges = title != initialTitle ||
        notes != initialNotes ||
        priority != initialPriority ||
        dueEpochDay != initialDueEpochDay ||
        dueMinutesOfDay != initialDueMinutesOfDay ||
        selectedTagIds != existingTagIds ||
        subItems != existingSubItems ||
        recurrenceType != initialRecurrenceType ||
        recurrenceDaysMask != initialRecurrenceDaysMask ||
        recurrenceInterval != initialRecurrenceInterval ||
        recurrenceAnchor != initialRecurrenceAnchor ||
        reminderUrgency != initialReminderUrgency

    val latestDirty by rememberUpdatedState(hasUnsavedChanges)
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { targetValue ->
            if (targetValue == SheetValue.Hidden && latestDirty) {
                showUnsavedDialog = true
                false
            } else {
                true
            }
        },
    )

    fun performSave() {
        if (title.isBlank()) return
        val base = existingTask ?: TaskItem(id = "", title = title.trim())
        onSave(
            base.copy(
                title = title.trim(),
                notes = notes.trim(),
                priority = priority,
                dueEpochDay = dueEpochDay,
                dueMinutesOfDay = dueMinutesOfDay,
                projectId = null,
                recurrenceType = recurrenceType,
                recurrenceDaysMask = recurrenceDaysMask,
                recurrenceInterval = recurrenceInterval.coerceAtLeast(1),
                recurrenceAnchor = recurrenceAnchor,
                reminderUrgency = reminderUrgency,
            ),
            selectedTagIds.toList(),
            subItems,
        )
        onDismiss()
    }

    fun requestClose() {
        if (hasUnsavedChanges) showUnsavedDialog = true else onDismiss()
    }

    BackHandler(enabled = hasUnsavedChanges) {
        showUnsavedDialog = true
    }

    ModalBottomSheet(
        onDismissRequest = { requestClose() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            EditorSheetHeader(
                title = if (existingTask == null) "New Task" else "Edit Task",
                hasUnsavedChanges = hasUnsavedChanges,
                canSave = title.isNotBlank(),
                onClose = { requestClose() },
                onSave = { performSave() },
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Task title") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            // Priority P1-P4
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Priority", style = MaterialTheme.typography.labelLarge, color = strideColors.mutedText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.label) },
                        )
                    }
                }
            }

            // Due Date
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val dueLabel = dueEpochDay?.let { LocalDate.ofEpochDay(it).format(dateFormatter) } ?: "No due date (Inbox)"
                Text("Due Date · $dueLabel", style = MaterialTheme.typography.labelLarge, color = strideColors.mutedText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val todayEpoch = today.toEpochDay()
                    val tomorrowEpoch = today.plusDays(1).toEpochDay()
                    val nextWeekEpoch = today.plusDays(7).toEpochDay()
                    FilterChip(
                        selected = dueEpochDay == null,
                        onClick = {
                            dueEpochDay = null
                            dueMinutesOfDay = null
                        },
                        label = { Text("None") },
                    )
                    FilterChip(
                        selected = dueEpochDay == todayEpoch,
                        onClick = { dueEpochDay = todayEpoch },
                        label = { Text("Today") },
                    )
                    FilterChip(
                        selected = dueEpochDay == tomorrowEpoch,
                        onClick = { dueEpochDay = tomorrowEpoch },
                        label = { Text("Tomorrow") },
                    )
                    FilterChip(
                        selected = dueEpochDay == nextWeekEpoch,
                        onClick = { dueEpochDay = nextWeekEpoch },
                        label = { Text("+7 Days") },
                    )
                }
            }

            // Due Time (when a due date is set)
            if (dueEpochDay != null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Time (optional)", style = MaterialTheme.typography.labelLarge, color = strideColors.mutedText)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            null to "Anytime",
                            agendaTimePresets.morningMinutes to "Morning (${agendaTimePresets.formatMinutes(agendaTimePresets.morningMinutes)})",
                            agendaTimePresets.afternoonMinutes to "Afternoon (${agendaTimePresets.formatMinutes(agendaTimePresets.afternoonMinutes)})",
                            agendaTimePresets.eveningMinutes to "Evening (${agendaTimePresets.formatMinutes(agendaTimePresets.eveningMinutes)})",
                            agendaTimePresets.nightMinutes to "Night (${agendaTimePresets.formatMinutes(agendaTimePresets.nightMinutes)})",
                        ).forEach { (mins, label) ->
                            FilterChip(
                                selected = dueMinutesOfDay == mins,
                                onClick = { dueMinutesOfDay = mins },
                                label = { Text(label) },
                            )
                        }
                    }
                }
            }

            // Unified Tags (scalable horizontal strip with optional full expand)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                var expandAllTags by remember { mutableStateOf(false) }
                val orderedTags = remember(tags, selectedTagIds) {
                    tags.sortedByDescending { it.id in selectedTagIds }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (selectedTagIds.isEmpty()) "Tags" else "Tags (${selectedTagIds.size} selected)",
                        style = MaterialTheme.typography.labelLarge,
                        color = strideColors.mutedText,
                    )
                    if (tags.size > 6) {
                        TextButton(onClick = { expandAllTags = !expandAllTags }) {
                            Text(
                                text = if (expandAllTags) "Compact" else "Show all (${tags.size})",
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
                if (tags.isNotEmpty()) {
                    if (expandAllTags) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            orderedTags.forEach { tag ->
                                val selected = tag.id in selectedTagIds
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        selectedTagIds = if (selected) selectedTagIds - tag.id else selectedTagIds + tag.id
                                    },
                                    label = { Text("#${tag.name}", maxLines = 1) },
                                )
                            }
                        }
                    } else {
                        androidx.compose.foundation.lazy.LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(orderedTags.size, key = { orderedTags[it].id }) { idx ->
                                val tag = orderedTags[idx]
                                val selected = tag.id in selectedTagIds
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        selectedTagIds = if (selected) selectedTagIds - tag.id else selectedTagIds + tag.id
                                    },
                                    label = { Text("#${tag.name}", maxLines = 1) },
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = newTagName,
                        onValueChange = { newTagName = it },
                        label = { Text("New tag") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        enabled = newTagName.isNotBlank(),
                        onClick = {
                            onCreateTag(newTagName.trim())
                            newTagName = ""
                        },
                        shape = RoundedCornerShape(12.dp),
                    ) { Text("Add") }
                }
            }

            // Repeat / Recurrence
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Repeat", style = MaterialTheme.typography.labelLarge, color = strideColors.mutedText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        null to "None",
                        com.meatproxy.habittracker.core.domain.model.ScheduleType.DAILY to "Daily",
                        com.meatproxy.habittracker.core.domain.model.ScheduleType.SPECIFIC_WEEKDAYS to "Weekdays",
                        com.meatproxy.habittracker.core.domain.model.ScheduleType.EVERY_N_DAYS to "Every N days",
                        com.meatproxy.habittracker.core.domain.model.ScheduleType.TIMES_PER_WEEK to "Weekly",
                        com.meatproxy.habittracker.core.domain.model.ScheduleType.TIMES_PER_MONTH to "Monthly",
                    ).forEach { (type, label) ->
                        FilterChip(
                            selected = recurrenceType == type,
                            onClick = {
                                recurrenceType = type
                                if (type != null && dueEpochDay == null) {
                                    dueEpochDay = today.toEpochDay()
                                }
                                if (type == com.meatproxy.habittracker.core.domain.model.ScheduleType.EVERY_N_DAYS && recurrenceInterval < 2) {
                                    recurrenceInterval = 3
                                }
                            },
                            label = { Text(label) },
                        )
                    }
                }

                if (recurrenceType == com.meatproxy.habittracker.core.domain.model.ScheduleType.SPECIFIC_WEEKDAYS) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        java.time.DayOfWeek.entries.forEach { day ->
                            val bit = 1 shl (day.value - 1)
                            val selected = (recurrenceDaysMask and bit) != 0
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    val nextMask = if (selected) recurrenceDaysMask and bit.inv() else recurrenceDaysMask or bit
                                    if (nextMask != 0) recurrenceDaysMask = nextMask
                                },
                                label = { Text(day.getDisplayName(java.time.format.TextStyle.SHORT, Locale.getDefault())) },
                            )
                        }
                    }
                }

                if (recurrenceType == com.meatproxy.habittracker.core.domain.model.ScheduleType.EVERY_N_DAYS) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(2, 3, 4, 7, 14, 30).forEach { days ->
                            FilterChip(
                                selected = recurrenceInterval == days,
                                onClick = { recurrenceInterval = days },
                                label = { Text("Every ${days}d") },
                            )
                        }
                    }
                }

                if (recurrenceType != null) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = recurrenceAnchor == com.meatproxy.habittracker.core.domain.model.RecurrenceAnchor.FIXED,
                            onClick = { recurrenceAnchor = com.meatproxy.habittracker.core.domain.model.RecurrenceAnchor.FIXED },
                            label = { Text("Fixed schedule") },
                        )
                        FilterChip(
                            selected = recurrenceAnchor == com.meatproxy.habittracker.core.domain.model.RecurrenceAnchor.AFTER_COMPLETION,
                            onClick = { recurrenceAnchor = com.meatproxy.habittracker.core.domain.model.RecurrenceAnchor.AFTER_COMPLETION },
                            label = { Text("After completion") },
                        )
                    }
                }
            }

            // Notification Urgency
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Reminder Urgency", style = MaterialTheme.typography.labelLarge, color = strideColors.mutedText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        com.meatproxy.habittracker.core.domain.model.ReminderUrgency.SILENT to "Silent",
                        com.meatproxy.habittracker.core.domain.model.ReminderUrgency.STANDARD to "Standard",
                        com.meatproxy.habittracker.core.domain.model.ReminderUrgency.ALARM to "Persistent / Alarm",
                    ).forEach { (urg, label) ->
                        FilterChip(
                            selected = reminderUrgency == urg,
                            onClick = { reminderUrgency = urg },
                            label = { Text(label) },
                        )
                    }
                }
            }

            // Nested Subtasks
            com.meatproxy.habittracker.features.common.ui.SubItemEditorSection(
                title = "Subtasks",
                ownerType = com.meatproxy.habittracker.core.domain.model.EntityOwnerType.TASK,
                ownerId = existingTask?.id.orEmpty(),
                items = subItems,
                allowNesting = true,
                onItemsChange = { subItems = it },
            )

            if (existingTask != null) {
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            onArchiveToggle(existingTask)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    ) { Text(if (existingTask.isArchived) "Restore" else "Archive") }

                    OutlinedButton(
                        onClick = {
                            onDelete(existingTask)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showUnsavedDialog) {
        UnsavedChangesDialog(
            canSave = title.isNotBlank(),
            onSave = {
                showUnsavedDialog = false
                performSave()
            },
            onDiscard = {
                showUnsavedDialog = false
                onDismiss()
            },
            onKeepEditing = { showUnsavedDialog = false },
        )
    }
}
