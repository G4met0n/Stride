package com.meatproxy.habittracker.features.planner.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meatproxy.habittracker.core.designsystem.palette.HabitColorPalette
import com.meatproxy.habittracker.core.designsystem.theme.StrideThemeTokens
import com.meatproxy.habittracker.core.domain.model.EntityOwnerType
import com.meatproxy.habittracker.features.focus.ui.FocusTarget
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Daily hourly Time-Blocking / Plan view.
 * Tap any hour row to schedule an unscheduled task or habit into that time slot.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlannerScreen(
    onStartFocus: ((FocusTarget) -> Unit)? = null,
    viewModel: PlannerViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strideColors = StrideThemeTokens.colors
    val headerFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()) }

    var slotPickerHour by remember { mutableStateOf<Int?>(null) }
    var selectedDuration by remember { mutableIntStateOf(30) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Date navigator (supports planning future days too)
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
                val label = when (state.selectedDate) {
                    state.today -> "Plan · Today (${state.selectedDate.format(headerFormatter)})"
                    state.today.plusDays(1) -> "Plan · Tomorrow (${state.selectedDate.format(headerFormatter)})"
                    else -> "Plan · ${state.selectedDate.format(headerFormatter)}"
                }
                Text(label, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Tap any hour to schedule · ${state.unscheduledTasks.size} unscheduled tasks",
                    style = MaterialTheme.typography.labelSmall,
                    color = strideColors.mutedText,
                )
            }
            IconButton(onClick = viewModel::nextDay) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next day")
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(state.orderedHours, key = { "hr-$it" }) { hour ->
                val blocks = state.blocksByHour[hour].orEmpty()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { slotPickerHour = hour }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        text = "%02d:00".format(hour),
                        style = MaterialTheme.typography.labelSmall,
                        color = strideColors.mutedText,
                        modifier = Modifier
                            .width(46.dp)
                            .padding(top = 6.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        HorizontalDivider(color = strideColors.cardBorder)
                        if (blocks.isEmpty()) {
                            Spacer(Modifier.height(26.dp))
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                blocks.forEach { positioned ->
                                    val block = positioned.item
                                    val accent = HabitColorPalette.fromKey(block.colorKey)
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                onStartFocus?.invoke(
                                                    FocusTarget(
                                                        ownerType = block.ownerType,
                                                        ownerId = block.id,
                                                        title = block.title,
                                                        defaultMinutes = block.durationMinutes,
                                                    ),
                                                )
                                            },
                                        shape = RoundedCornerShape(10.dp),
                                        color = accent.primary.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.45f)),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = block.title,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textDecoration = if (block.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                                )
                                                val kind = if (block.ownerType == EntityOwnerType.HABIT) "Habit" else "Task"
                                                val timeLabel = "%02d:%02d".format(block.startMinutes / 60, block.startMinutes % 60)
                                                Text(
                                                    text = "$kind · $timeLabel (${block.durationMinutes}m)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = accent.primary,
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    if (block.ownerType == EntityOwnerType.TASK) {
                                                        viewModel.unscheduleTaskSlot(block.id)
                                                    } else {
                                                        viewModel.clearHabitSlot(block.id)
                                                    }
                                                },
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Close,
                                                    contentDescription = "Unschedule",
                                                    tint = strideColors.mutedText,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    slotPickerHour?.let { hour ->
        AlertDialog(
            onDismissRequest = { slotPickerHour = null },
            title = { Text("Schedule at %02d:00".format(hour)) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Duration", style = MaterialTheme.typography.labelMedium, color = strideColors.mutedText)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(15, 30, 45, 60, 90).forEach { mins ->
                            FilterChip(
                                selected = selectedDuration == mins,
                                onClick = { selectedDuration = mins },
                                label = { Text("${mins}m") },
                            )
                        }
                    }

                    if (state.unscheduledTasks.isEmpty() && state.unscheduledHabits.isEmpty()) {
                        Text(
                            text = "All tasks and habits for this day already have time slots.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = strideColors.mutedText,
                        )
                    } else {
                        if (state.unscheduledTasks.isNotEmpty()) {
                            Text("Tasks (${state.unscheduledTasks.size})", style = MaterialTheme.typography.labelMedium, color = strideColors.mutedText)
                            state.unscheduledTasks.forEach { task ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.scheduleTaskIntoSlot(task, hour, selectedDuration)
                                            slotPickerHour = null
                                        },
                                    shape = RoundedCornerShape(10.dp),
                                    color = strideColors.cardSurface,
                                    border = BorderStroke(1.dp, strideColors.cardBorder),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(task.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }

                        if (state.unscheduledHabits.isNotEmpty()) {
                            Text("Habits (${state.unscheduledHabits.size})", style = MaterialTheme.typography.labelMedium, color = strideColors.mutedText)
                            state.unscheduledHabits.forEach { habit ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.scheduleHabitIntoSlot(habit, hour)
                                            slotPickerHour = null
                                        },
                                    shape = RoundedCornerShape(10.dp),
                                    color = strideColors.cardSurface,
                                    border = BorderStroke(1.dp, strideColors.cardBorder),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(habit.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { slotPickerHour = null }) { Text("Close") }
            },
        )
    }
}
