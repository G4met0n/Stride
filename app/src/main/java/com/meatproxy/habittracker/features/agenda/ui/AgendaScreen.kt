package com.meatproxy.habittracker.features.agenda.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meatproxy.habittracker.core.designsystem.components.HabitIconBadge
import com.meatproxy.habittracker.core.designsystem.components.StrideHaptics
import com.meatproxy.habittracker.core.designsystem.palette.HabitColorPalette
import com.meatproxy.habittracker.core.designsystem.theme.StrideThemeTokens
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitType
import com.meatproxy.habittracker.features.agenda.domain.AgendaGrouper
import com.meatproxy.habittracker.features.agenda.domain.AgendaItemUi
import com.meatproxy.habittracker.features.habits.ui.components.NumericLogDialog
import com.meatproxy.habittracker.features.habits.ui.components.formatNumber
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun AgendaScreen(
    onOpenJournalComposer: (Habit, Long) -> Unit,
    onEditHabit: (Habit) -> Unit,
    viewModel: AgendaViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strideColors = StrideThemeTokens.colors
    val view = LocalView.current
    var numericTarget by remember { mutableStateOf<AgendaItemUi?>(null) }

    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()) }
    val isToday = state.selectedDate == state.today

    Column(modifier = Modifier.fillMaxSize()) {
        // Date Navigation Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = viewModel::previousDay) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous day")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (isToday) "Today · ${state.selectedDate.format(dateFormatter)}" else state.selectedDate.format(dateFormatter),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (!isToday) {
                    TextButton(onClick = viewModel::jumpToToday) {
                        Text("Today", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            IconButton(onClick = viewModel::nextDay, enabled = !isToday) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next day")
            }
        }

        // Daily Progress Summary
        if (state.totalScheduledCount > 0) {
            val progress = (state.completedCount.toFloat() / state.totalScheduledCount).coerceIn(0f, 1f)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Daily Progress",
                        style = MaterialTheme.typography.labelLarge,
                        color = strideColors.mutedText,
                    )
                    Text(
                        text = "${state.completedCount} / ${state.totalScheduledCount}",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                )
            }
        }

        if (state.sections.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No habits scheduled for this day.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = strideColors.mutedText,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                state.sections.forEach { section ->
                    item(key = "header-${section.period.name}") {
                        Text(
                            text = section.period.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = strideColors.mutedText,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                        )
                    }

                    items(section.items, key = { it.habit.id }) { item ->
                        val accent = HabitColorPalette.fromKey(item.habit.colorKey)
                        val timeText = AgendaGrouper.formatMinutes(item.effectiveMinutesOfDay)

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEditHabit(item.habit) },
                            shape = RoundedCornerShape(18.dp),
                            color = strideColors.cardSurface,
                            border = BorderStroke(1.dp, strideColors.cardBorder),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    HabitIconBadge(
                                        iconType = item.habit.iconType,
                                        iconValue = item.habit.iconValue,
                                        accentColor = accent.primary,
                                        size = 38.dp,
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.habit.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            if (timeText != null) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        Icons.Rounded.Schedule,
                                                        contentDescription = null,
                                                        tint = strideColors.mutedText,
                                                        modifier = Modifier.size(13.dp),
                                                    )
                                                    Spacer(Modifier.width(3.dp))
                                                    Text(
                                                        text = timeText,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = strideColors.mutedText,
                                                    )
                                                }
                                            }
                                            if (item.isFreeDay) {
                                                Text(
                                                    text = "Rest day",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = strideColors.mutedText,
                                                )
                                            } else if (item.habit.type == HabitType.COUNTED || item.habit.type == HabitType.MEASURABLE) {
                                                Text(
                                                    text = "${formatNumber(item.currentValue)} / ${formatNumber(item.habit.targetValue)} ${item.habit.unit}".trim(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = strideColors.mutedText,
                                                )
                                            }
                                        }
                                    }

                                    // Quick journal note button
                                    IconButton(
                                        onClick = { onOpenJournalComposer(item.habit, state.selectedDate.toEpochDay()) },
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.EditNote,
                                            contentDescription = "Add journal note",
                                            tint = strideColors.mutedText,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }

                                    Spacer(Modifier.width(4.dp))

                                    // Primary check button
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(
                                                when {
                                                    item.isRelapse -> strideColors.relapseColor
                                                    item.isCompleted -> accent.primary
                                                    else -> accent.primary.copy(alpha = 0.14f)
                                                },
                                            )
                                            .clickable {
                                                if (item.habit.type == HabitType.MEASURABLE) {
                                                    numericTarget = item
                                                } else {
                                                    if (state.hapticsEnabled) StrideHaptics.performCheckIn(view)
                                                    viewModel.toggleHabit(item.habit)
                                                }
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        when {
                                            item.isRelapse -> Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                            item.isCompleted && item.habit.type == HabitType.QUIT -> Icon(Icons.Rounded.Shield, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                            item.isCompleted -> Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                            else -> Icon(Icons.Rounded.Add, null, tint = accent.primary, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }

                                // Inline Sub-Checklists (TickOff Parity)
                                if (item.checklistRows.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    val doneSub = item.checklistRows.count { it.isCompleted }
                                    Text(
                                        text = "Checklist ($doneSub/${item.checklistRows.size})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = strideColors.mutedText,
                                        modifier = Modifier.padding(bottom = 2.dp),
                                    )
                                    item.checklistRows.forEach { row ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    if (state.hapticsEnabled) StrideHaptics.performTick(view)
                                                    viewModel.toggleChecklistItem(row.item.id, row.isCompleted)
                                                },
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Checkbox(
                                                checked = row.isCompleted,
                                                onCheckedChange = {
                                                    if (state.hapticsEnabled) StrideHaptics.performTick(view)
                                                    viewModel.toggleChecklistItem(row.item.id, row.isCompleted)
                                                },
                                                modifier = Modifier.size(32.dp),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = row.item.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                textDecoration = if (row.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                                color = if (row.isCompleted) strideColors.mutedText else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f),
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

    numericTarget?.let { target ->
        NumericLogDialog(
            habit = target.habit,
            currentValue = target.currentValue,
            isFreeDay = target.isFreeDay,
            onConfirmValue = { viewModel.setNumericValue(target.habit, it) },
            onToggleFreeDay = { viewModel.toggleFreeDay(target.habit) },
            onDismiss = { numericTarget = null },
        )
    }
}
