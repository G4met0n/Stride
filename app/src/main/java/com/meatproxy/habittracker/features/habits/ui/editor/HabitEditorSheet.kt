package com.meatproxy.habittracker.features.habits.ui.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.meatproxy.habittracker.core.designsystem.components.HabitIconBadge
import com.meatproxy.habittracker.core.designsystem.palette.HabitColorPalette
import com.meatproxy.habittracker.core.designsystem.theme.StrideThemeTokens
import com.meatproxy.habittracker.core.domain.engine.ColorPhaseEngine
import com.meatproxy.habittracker.core.domain.model.Category
import com.meatproxy.habittracker.core.domain.model.ChecklistItem
import com.meatproxy.habittracker.core.domain.model.ColorPhaseMode
import com.meatproxy.habittracker.core.domain.model.ColorPhaseStop
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitType
import com.meatproxy.habittracker.core.domain.model.IconType
import com.meatproxy.habittracker.core.domain.model.ScheduleType
import com.meatproxy.habittracker.core.domain.model.TargetMode
import com.meatproxy.habittracker.features.habits.ui.components.ColorPhaseLegendRow
import com.meatproxy.habittracker.features.habits.ui.components.IconEmojiPickerSheet
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID

private val PhaseSwatchColors = listOf(
    0xFFEF4444, // Red
    0xFFEA580C, // Deep Orange
    0xFFF5A642, // Amber Orange
    0xFFEAB308, // Gold Yellow
    0xFF3B6653, // Muted Sage
    0xFF5DB87B, // Medium Green
    0xFF8FFFC1, // Bright Ideal Mint
    0xFF10B981, // Emerald
    0xFF06B6D4, // Cyan
    0xFF3B82F6, // Azure
    0xFF8B5CF6, // Violet
    0xFFEC4899, // Magenta
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HabitEditorSheet(
    existingHabit: Habit?,
    existingCategoryIds: Set<String>,
    existingChecklistItems: List<ChecklistItem> = emptyList(),
    allCategories: List<Category>,
    today: LocalDate,
    onSave: (Habit, List<String>, List<ChecklistItem>) -> Unit,
    onArchiveToggle: ((Habit) -> Unit)? = null,
    onDelete: ((Habit) -> Unit)? = null,
    onCreateCategory: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val strideColors = StrideThemeTokens.colors
    val habitId = remember(existingHabit) { existingHabit?.id ?: UUID.randomUUID().toString() }

    var name by remember { mutableStateOf(existingHabit?.name ?: "") }
    var description by remember { mutableStateOf(existingHabit?.description ?: "") }
    var type by remember { mutableStateOf(existingHabit?.type ?: HabitType.BOOLEAN) }
    var colorKey by remember { mutableStateOf(existingHabit?.colorKey ?: "emerald") }
    var iconType by remember { mutableStateOf(existingHabit?.iconType ?: IconType.VECTOR) }
    var iconValue by remember { mutableStateOf(existingHabit?.iconValue ?: "check_circle") }
    var targetValueText by remember {
        mutableStateOf(
            existingHabit?.targetValue?.let {
                if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
            } ?: "1",
        )
    }
    var unit by remember { mutableStateOf(existingHabit?.unit ?: "") }
    var targetMode by remember { mutableStateOf(existingHabit?.targetMode ?: TargetMode.AT_LEAST) }
    var idealToleranceText by remember {
        mutableStateOf(
            existingHabit?.idealTolerance?.let {
                if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
            } ?: "0.5",
        )
    }
    var colorPhaseMode by remember { mutableStateOf(existingHabit?.colorPhaseMode ?: ColorPhaseMode.AUTOMATIC) }
    var customStops by remember {
        mutableStateOf(
            existingHabit?.customColorStops?.takeIf { it.isNotEmpty() }
                ?: ColorPhaseEngine.defaultCustomStopsFor(
                    targetValue = existingHabit?.targetValue ?: 8.0,
                    unit = existingHabit?.unit ?: "h",
                ),
        )
    }
    var editingStopIndex by remember { mutableStateOf<Int?>(null) }

    var scheduleType by remember { mutableStateOf(existingHabit?.scheduleType ?: ScheduleType.DAILY) }
    var selectedWeekdays by remember {
        mutableStateOf(Habit.daysFromMask(existingHabit?.scheduleDaysMask ?: Habit.ALL_DAYS_MASK))
    }
    var scheduleTargetCount by remember { mutableIntStateOf(existingHabit?.scheduleTargetCount ?: 3) }
    var dueMinutesOfDay by remember { mutableStateOf(existingHabit?.dueMinutesOfDay) }
    var streakGoalText by remember { mutableStateOf(existingHabit?.streakGoal?.toString() ?: "") }
    var selectedCategoryIds by remember { mutableStateOf(existingCategoryIds) }

    // Sub-checklists editable directly on the habit page (TickOff parity)
    var checklistItems by remember(existingChecklistItems) { mutableStateOf(existingChecklistItems) }
    var newChecklistTitle by remember { mutableStateOf("") }

    var showIconPicker by remember { mutableStateOf(false) }
    var showNewCategoryDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val accent = HabitColorPalette.fromKey(colorKey)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header + Save button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (existingHabit == null) "New Habit" else "Edit Habit",
                    style = MaterialTheme.typography.titleLarge,
                )
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        val parsedTarget = when (type) {
                            HabitType.BOOLEAN, HabitType.QUIT -> 1.0
                            HabitType.COUNTED, HabitType.MEASURABLE ->
                                (targetValueText.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.1)
                        }
                        val parsedTol = (idealToleranceText.toDoubleOrNull() ?: 0.5).coerceAtLeast(0.0)
                        val effectiveTargetMode = if (type == HabitType.COUNTED || type == HabitType.MEASURABLE) {
                            targetMode
                        } else {
                            TargetMode.AT_LEAST
                        }
                        val habit = Habit(
                            id = habitId,
                            name = name.trim(),
                            description = description.trim(),
                            type = type,
                            colorKey = colorKey,
                            iconType = iconType,
                            iconValue = iconValue,
                            targetValue = parsedTarget,
                            unit = if (type == HabitType.COUNTED || type == HabitType.MEASURABLE) unit.trim() else "",
                            targetMode = effectiveTargetMode,
                            idealTolerance = parsedTol,
                            colorPhaseMode = if (effectiveTargetMode == TargetMode.IDEAL_RANGE) colorPhaseMode else ColorPhaseMode.AUTOMATIC,
                            customColorStops = if (effectiveTargetMode == TargetMode.IDEAL_RANGE && colorPhaseMode == ColorPhaseMode.CUSTOM_STOPS) {
                                customStops
                            } else {
                                emptyList()
                            },
                            scheduleType = scheduleType,
                            scheduleDaysMask = if (scheduleType == ScheduleType.SPECIFIC_WEEKDAYS) {
                                Habit.maskFromDays(selectedWeekdays.ifEmpty { DayOfWeek.entries.toSet() })
                            } else {
                                Habit.ALL_DAYS_MASK
                            },
                            scheduleTargetCount = scheduleTargetCount.coerceAtLeast(1),
                            startEpochDay = existingHabit?.startEpochDay ?: today.toEpochDay(),
                            dueMinutesOfDay = dueMinutesOfDay,
                            streakGoal = streakGoalText.toIntOrNull()?.takeIf { it > 0 },
                            sortOrder = existingHabit?.sortOrder ?: 0,
                            isArchived = existingHabit?.isArchived ?: false,
                            createdAtEpochMs = existingHabit?.createdAtEpochMs ?: 0L,
                            updatedAtEpochMs = existingHabit?.updatedAtEpochMs ?: 0L,
                        )
                        val orderedChecklist = checklistItems.mapIndexed { idx, item ->
                            item.copy(habitId = habitId, sortOrder = idx)
                        }
                        onSave(habit, selectedCategoryIds.toList(), orderedChecklist)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("Save", color = Color.White)
                }
            }

            // Live Preview Card + Icon Picker Trigger
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = strideColors.cardSurface,
                border = BorderStroke(1.dp, strideColors.cardBorder),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.clickable { showIconPicker = true },
                        contentAlignment = Alignment.BottomEnd,
                    ) {
                        HabitIconBadge(
                            iconType = iconType,
                            iconValue = iconValue,
                            accentColor = accent.primary,
                            size = 52.dp,
                            cornerRadius = 14.dp,
                        )
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(accent.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Change icon",
                                tint = Color.White,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }

                    Spacer(Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = name.ifBlank { "Habit Name" },
                            style = MaterialTheme.typography.titleMedium,
                            color = if (name.isBlank()) strideColors.mutedText else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = description.ifBlank { "Tap icon to choose from 200+ icons or emojis" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = strideColors.mutedText,
                        )
                    }
                }
            }

            // Name & Description
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                placeholder = { Text("e.g. Sleep, Morning Run, Drink Water") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description (optional)") },
                placeholder = { Text("Short cue or motivation") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            // 32 Curated Colors
            SectionLabel("Accent Color")
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
            ) {
                items(HabitColorPalette.all, key = { it.key }) { colorOption ->
                    val selected = colorOption.key == colorKey
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(colorOption.primary)
                            .then(
                                if (selected) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                else Modifier,
                            )
                            .clickable { colorKey = colorOption.key },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = colorOption.name,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            // Habit Type
            SectionLabel("Habit Type")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    HabitType.BOOLEAN to "Yes / No",
                    HabitType.COUNTED to "Counted",
                    HabitType.MEASURABLE to "Measurable",
                    HabitType.QUIT to "Quit / Abstain",
                ).forEach { (habitType, label) ->
                    FilterChip(
                        selected = type == habitType,
                        onClick = {
                            type = habitType
                            if (habitType == HabitType.COUNTED && targetValueText == "1") {
                                targetValueText = "8"
                                if (unit.isBlank()) unit = "glasses"
                            } else if (habitType == HabitType.MEASURABLE && targetValueText == "1") {
                                targetValueText = "8"
                                if (unit.isBlank()) unit = "h"
                            }
                        },
                        label = { Text(label) },
                    )
                }
            }

            if (type == HabitType.COUNTED || type == HabitType.MEASURABLE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = targetValueText,
                        onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d*$"))) targetValueText = it },
                        label = { Text("Target Amount") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unit") },
                        placeholder = { Text(if (type == HabitType.COUNTED) "glasses" else "h / min / pages") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    )
                }

                // Goal Evaluation Mode (At Least vs Ideal Target where both < and > are worse)
                SectionLabel("Target Evaluation")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = targetMode == TargetMode.AT_LEAST,
                        onClick = { targetMode = TargetMode.AT_LEAST },
                        label = { Text("At Least (≥ target)") },
                    )
                    FilterChip(
                        selected = targetMode == TargetMode.IDEAL_RANGE,
                        onClick = { targetMode = TargetMode.IDEAL_RANGE },
                        label = { Text("Ideal Target (< or > worse)") },
                    )
                }

                if (targetMode == TargetMode.IDEAL_RANGE) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = strideColors.cardSurface,
                        border = BorderStroke(1.dp, strideColors.cardBorder),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = idealToleranceText,
                                onValueChange = {
                                    if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d*$"))) idealToleranceText = it
                                },
                                label = { Text("Ideal Tolerance (± ${unit.ifBlank { "units" }})") },
                                placeholder = { Text("0.5") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )

                            SectionLabel("Color Phases")
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = colorPhaseMode == ColorPhaseMode.AUTOMATIC,
                                    onClick = { colorPhaseMode = ColorPhaseMode.AUTOMATIC },
                                    label = { Text("Automatic") },
                                )
                                FilterChip(
                                    selected = colorPhaseMode == ColorPhaseMode.CUSTOM_STOPS,
                                    onClick = {
                                        colorPhaseMode = ColorPhaseMode.CUSTOM_STOPS
                                        if (customStops.isEmpty()) {
                                            customStops = ColorPhaseEngine.defaultCustomStopsFor(
                                                targetValue = targetValueText.toDoubleOrNull() ?: 8.0,
                                                unit = unit,
                                            )
                                        }
                                    },
                                    label = { Text("Advanced (Exact Stops)") },
                                )
                            }

                            val previewHabit = Habit(
                                id = "preview",
                                name = name,
                                type = type,
                                targetValue = (targetValueText.toDoubleOrNull() ?: 8.0).coerceAtLeast(0.1),
                                unit = unit,
                                targetMode = TargetMode.IDEAL_RANGE,
                                idealTolerance = idealToleranceText.toDoubleOrNull() ?: 0.5,
                                colorPhaseMode = colorPhaseMode,
                                customColorStops = customStops,
                            )
                            ColorPhaseLegendRow(items = ColorPhaseEngine.buildLegend(previewHabit))

                            if (colorPhaseMode == ColorPhaseMode.CUSTOM_STOPS) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    customStops.forEachIndexed { idx, stop ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(stop.colorHex))
                                                    .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f), CircleShape)
                                                    .clickable { editingStopIndex = idx },
                                            )
                                            OutlinedTextField(
                                                value = stop.maxValue?.let {
                                                    if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
                                                } ?: "",
                                                onValueChange = { txt ->
                                                    if (txt.isEmpty() || txt.matches(Regex("^\\d*\\.?\\d*$"))) {
                                                        val updated = customStops.toMutableList()
                                                        updated[idx] = stop.copy(maxValue = txt.toDoubleOrNull())
                                                        customStops = updated
                                                    }
                                                },
                                                label = { Text(if (stop.maxValue == null) "Above (∞)" else "Up to") },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                modifier = Modifier.weight(1f),
                                            )
                                            OutlinedTextField(
                                                value = stop.label,
                                                onValueChange = { lbl ->
                                                    val updated = customStops.toMutableList()
                                                    updated[idx] = stop.copy(label = lbl)
                                                    customStops = updated
                                                },
                                                label = { Text("Label") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (customStops.size > 2) {
                                                IconButton(
                                                    onClick = {
                                                        customStops = customStops.filterIndexed { i, _ -> i != idx }
                                                    },
                                                ) {
                                                    Icon(Icons.Rounded.Close, contentDescription = "Remove stop")
                                                }
                                            }
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            customStops = customStops + ColorPhaseStop(
                                                maxValue = (targetValueText.toDoubleOrNull() ?: 8.0) + 1.0,
                                                colorHex = ColorPhaseEngine.COLOR_OVER_MODERATE,
                                                label = "",
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Add Color Stop")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Flexible Schedule
            SectionLabel("Schedule")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    ScheduleType.DAILY to "Daily",
                    ScheduleType.SPECIFIC_WEEKDAYS to "Specific Days",
                    ScheduleType.TIMES_PER_WEEK to "X / Week",
                    ScheduleType.TIMES_PER_MONTH to "X / Month",
                    ScheduleType.EVERY_N_DAYS to "Every N Days",
                ).forEach { (sched, label) ->
                    FilterChip(
                        selected = scheduleType == sched,
                        onClick = { scheduleType = sched },
                        label = { Text(label) },
                    )
                }
            }

            when (scheduleType) {
                ScheduleType.SPECIFIC_WEEKDAYS -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        DayOfWeek.entries.forEach { day ->
                            val selected = selectedWeekdays.contains(day)
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) accent.primary else strideColors.emptyTile)
                                    .clickable {
                                        selectedWeekdays = if (selected) {
                                            (selectedWeekdays - day).ifEmpty { setOf(day) }
                                        } else {
                                            selectedWeekdays + day
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = day.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                ScheduleType.TIMES_PER_WEEK,
                ScheduleType.TIMES_PER_MONTH,
                ScheduleType.EVERY_N_DAYS,
                -> {
                    val maxVal = when (scheduleType) {
                        ScheduleType.TIMES_PER_WEEK -> 7
                        ScheduleType.TIMES_PER_MONTH -> 31
                        else -> 30
                    }
                    val label = when (scheduleType) {
                        ScheduleType.TIMES_PER_WEEK -> "$scheduleTargetCount times per week"
                        ScheduleType.TIMES_PER_MONTH -> "$scheduleTargetCount times per month"
                        else -> "Every $scheduleTargetCount days"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { if (scheduleTargetCount > 1) scheduleTargetCount-- },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                            ) { Text("-") }
                            OutlinedButton(
                                onClick = { if (scheduleTargetCount < maxVal) scheduleTargetCount++ },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                            ) { Text("+") }
                        }
                    }
                }

                ScheduleType.DAILY -> Unit
            }

            // Optional Time of Day (for Agenda ordering)
            SectionLabel("Time of Day (Agenda)")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    null to "Anytime",
                    8 * 60 to "Morning (8:00)",
                    13 * 60 to "Afternoon (13:00)",
                    19 * 60 to "Evening (19:00)",
                    21 * 60 to "Night (21:00)",
                ).forEach { (minutes, label) ->
                    FilterChip(
                        selected = dueMinutesOfDay == minutes,
                        onClick = { dueMinutesOfDay = minutes },
                        label = { Text(label) },
                    )
                }
            }

            // Sub-Checklist Items (TickOff Parity)
            SectionLabel("Sub-Checklist (optional)")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                checklistItems.forEachIndexed { index, item ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = strideColors.cardSurface,
                        border = BorderStroke(1.dp, strideColors.cardBorder),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${index + 1}. ${item.title}",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = {
                                    checklistItems = checklistItems.filterNot { it.id == item.id }
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove sub-item", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = newChecklistTitle,
                        onValueChange = { newChecklistTitle = it },
                        placeholder = { Text("Add a checklist step...") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        enabled = newChecklistTitle.isNotBlank(),
                        onClick = {
                            checklistItems = checklistItems + ChecklistItem(
                                id = UUID.randomUUID().toString(),
                                habitId = habitId,
                                title = newChecklistTitle.trim(),
                                sortOrder = checklistItems.size,
                                dueMinutesOfDay = dueMinutesOfDay,
                            )
                            newChecklistTitle = ""
                        },
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add step", modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Optional Streak Goal
            OutlinedTextField(
                value = streakGoalText,
                onValueChange = { if (it.isEmpty() || it.all(Char::isDigit)) streakGoalText = it },
                label = { Text("Streak Goal (optional, days)") },
                placeholder = { Text("e.g. 30") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            // Categories / Tags
            SectionLabel("Categories / Tags")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                allCategories.forEach { cat ->
                    val selected = selectedCategoryIds.contains(cat.id)
                    FilterChip(
                        selected = selected,
                        onClick = {
                            selectedCategoryIds = if (selected) {
                                selectedCategoryIds - cat.id
                            } else {
                                selectedCategoryIds + cat.id
                            }
                        },
                        label = { Text(cat.name) },
                    )
                }
                FilterChip(
                    selected = false,
                    onClick = { showNewCategoryDialog = true },
                    leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("New Tag") },
                )
            }

            // Archive & Delete controls for existing habits
            if (existingHabit != null) {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (onArchiveToggle != null) {
                        OutlinedButton(
                            onClick = {
                                onArchiveToggle(existingHabit)
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(
                                imageVector = if (existingHabit.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (existingHabit.isArchived) "Unarchive" else "Archive")
                        }
                    }
                    if (onDelete != null) {
                        OutlinedButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Delete")
                        }
                    }
                }
            }
        }
    }

    if (showIconPicker) {
        IconEmojiPickerSheet(
            currentType = iconType,
            currentValue = iconValue,
            accentColor = accent.primary,
            onSelect = { newType, newVal ->
                iconType = newType
                iconValue = newVal
            },
            onDismiss = { showIconPicker = false },
        )
    }

    // Color picker dialog for an Advanced Custom Color Stop
    editingStopIndex?.let { stopIdx ->
        val stop = customStops.getOrNull(stopIdx)
        if (stop != null) {
            AlertDialog(
                onDismissRequest = { editingStopIndex = null },
                title = { Text("Choose Stop Color") },
                text = {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PhaseSwatchColors.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .then(
                                        if (stop.colorHex == hex) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        else Modifier,
                                    )
                                    .clickable {
                                        val updated = customStops.toMutableList()
                                        updated[stopIdx] = stop.copy(colorHex = hex)
                                        customStops = updated
                                        editingStopIndex = null
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (stop.colorHex == hex) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { editingStopIndex = null }) { Text("Done") }
                },
            )
        }
    }

    if (showNewCategoryDialog) {
        var newTagName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewCategoryDialog = false },
            title = { Text("New Tag") },
            text = {
                OutlinedTextField(
                    value = newTagName,
                    onValueChange = { newTagName = it },
                    label = { Text("Tag name") },
                    placeholder = { Text("e.g. Health, Morning, Study") },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(
                    enabled = newTagName.isNotBlank(),
                    onClick = {
                        onCreateCategory(newTagName.trim())
                        showNewCategoryDialog = false
                    },
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewCategoryDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showDeleteConfirm && existingHabit != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete \"${existingHabit.name}\"?") },
            text = { Text("This permanently deletes the habit and its completion history. Consider archiving if you want to keep its history.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(existingHabit)
                        showDeleteConfirm = false
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = StrideThemeTokens.colors.mutedText,
    )
}
