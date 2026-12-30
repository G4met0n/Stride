package com.meatproxy.habittracker.features.habits.ui.editor

import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import com.meatproxy.habittracker.features.common.ui.EditorSheetHeader
import com.meatproxy.habittracker.features.common.ui.UnsavedChangesDialog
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
    agendaTimePresets: com.meatproxy.habittracker.core.domain.model.AgendaTimePresets =
        com.meatproxy.habittracker.core.domain.model.AgendaTimePresets(),
    colorPhaseContext: com.meatproxy.habittracker.core.domain.engine.ColorPhaseContext =
        com.meatproxy.habittracker.core.domain.engine.ColorPhaseContext(),
    onSave: (
        Habit,
        List<String>,
        List<ChecklistItem>,
        com.meatproxy.habittracker.core.domain.engine.TypeConversionMode,
    ) -> Unit,
    onArchiveToggle: ((Habit) -> Unit)? = null,
    onDelete: ((Habit) -> Unit)? = null,
    onCreateCategory: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val strideColors = StrideThemeTokens.colors
    val habitId = remember(existingHabit) { existingHabit?.id ?: UUID.randomUUID().toString() }

    val initialName = existingHabit?.name ?: ""
    val initialDescription = existingHabit?.description ?: ""
    val initialType = when (existingHabit?.type) {
        HabitType.COUNTED, HabitType.MEASURABLE, HabitType.DURATION -> HabitType.MEASURABLE
        HabitType.QUIT -> HabitType.QUIT
        else -> HabitType.BOOLEAN
    }
    val initialColorKey = existingHabit?.colorKey ?: "emerald"
    val initialIconType = existingHabit?.iconType ?: IconType.VECTOR
    val initialIconValue = existingHabit?.iconValue ?: "check_circle"
    val initialTargetText = existingHabit?.targetValue?.let {
        if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
    } ?: "1"
    val initialUnit = existingHabit?.unit ?: ""
    val initialTargetMode = existingHabit?.targetMode ?: TargetMode.AT_LEAST
    val initialIdealTolText = existingHabit?.idealTolerance?.let {
        if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
    } ?: "0.5"
    val initialColorPhaseMode = existingHabit?.colorPhaseMode ?: ColorPhaseMode.AUTOMATIC
    val initialCustomStops = existingHabit?.customColorStops?.takeIf { it.isNotEmpty() }
        ?: ColorPhaseEngine.defaultCustomStopsFor(
            targetValue = existingHabit?.targetValue ?: 8.0,
            unit = existingHabit?.unit ?: "h",
        )
    val initialScheduleType = existingHabit?.scheduleType ?: ScheduleType.DAILY
    val initialWeekdays = Habit.daysFromMask(existingHabit?.scheduleDaysMask ?: Habit.ALL_DAYS_MASK)
    val initialScheduleTargetCount = existingHabit?.scheduleTargetCount ?: 3
    val initialDueMinutesOfDay = existingHabit?.dueMinutesOfDay
    val initialStreakGoalText = existingHabit?.streakGoal?.toString() ?: ""
    val initialStretchValueText = existingHabit?.stretchValue?.let {
        if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
    } ?: ""
    val initialDailyCapText = existingHabit?.dailyCap?.let {
        if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
    } ?: ""
    val initialReminderUrgency = existingHabit?.reminderUrgency
        ?: com.meatproxy.habittracker.core.domain.model.ReminderUrgency.STANDARD
    val initialTimerEnabled = existingHabit?.timerEnabled ?: false
    val initialTimerAutoLog = existingHabit?.timerAutoLog ?: false
    val initialRequireExactInput = existingHabit?.requireExactInput ?: false
    val initialCompleteWhenValueLogged = existingHabit?.completeWhenValueLogged ?: false
    val initialSyncChecklist = existingHabit?.syncChecklistWithCompletion ?: false

    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }
    var type by remember { mutableStateOf(initialType) }
    var colorKey by remember { mutableStateOf(initialColorKey) }
    var iconType by remember { mutableStateOf(initialIconType) }
    var iconValue by remember { mutableStateOf(initialIconValue) }
    var targetValueText by remember { mutableStateOf(initialTargetText) }
    var unit by remember { mutableStateOf(initialUnit) }
    var targetMode by remember { mutableStateOf(initialTargetMode) }
    var idealToleranceText by remember { mutableStateOf(initialIdealTolText) }
    var colorPhaseMode by remember { mutableStateOf(initialColorPhaseMode) }
    var customStops by remember { mutableStateOf(initialCustomStops) }
    var editingStopIndex by remember { mutableStateOf<Int?>(null) }

    var scheduleType by remember { mutableStateOf(initialScheduleType) }
    var selectedWeekdays by remember { mutableStateOf(initialWeekdays) }
    var scheduleTargetCount by remember { mutableIntStateOf(initialScheduleTargetCount) }
    var dueMinutesOfDay by remember { mutableStateOf(initialDueMinutesOfDay) }
    var streakGoalText by remember { mutableStateOf(initialStreakGoalText) }
    var stretchValueText by remember { mutableStateOf(initialStretchValueText) }
    var dailyCapText by remember { mutableStateOf(initialDailyCapText) }
    var reminderUrgency by remember { mutableStateOf(initialReminderUrgency) }
    var timerEnabled by remember { mutableStateOf(initialTimerEnabled) }
    var timerAutoLog by remember { mutableStateOf(initialTimerAutoLog) }
    var requireExactInput by remember { mutableStateOf(initialRequireExactInput) }
    var completeWhenValueLogged by remember { mutableStateOf(initialCompleteWhenValueLogged) }
    var syncChecklistWithCompletion by remember { mutableStateOf(initialSyncChecklist) }
    var selectedCategoryIds by remember { mutableStateOf(existingCategoryIds) }

    // Sub-checklists editable directly on the habit page (TickOff parity)
    var checklistItems by remember(existingChecklistItems) { mutableStateOf(existingChecklistItems) }
    var newChecklistTitle by remember { mutableStateOf("") }

    var showIconPicker by remember { mutableStateOf(false) }
    var showNewCategoryDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showUnsavedDialog by remember { mutableStateOf(false) }
    var showTypeConversionDialog by remember { mutableStateOf(false) }

    val hasUnsavedChanges = name != initialName ||
        description != initialDescription ||
        type != initialType ||
        colorKey != initialColorKey ||
        iconType != initialIconType ||
        iconValue != initialIconValue ||
        targetValueText != initialTargetText ||
        unit != initialUnit ||
        targetMode != initialTargetMode ||
        idealToleranceText != initialIdealTolText ||
        colorPhaseMode != initialColorPhaseMode ||
        customStops != initialCustomStops ||
        scheduleType != initialScheduleType ||
        selectedWeekdays != initialWeekdays ||
        scheduleTargetCount != initialScheduleTargetCount ||
        dueMinutesOfDay != initialDueMinutesOfDay ||
        streakGoalText != initialStreakGoalText ||
        stretchValueText != initialStretchValueText ||
        dailyCapText != initialDailyCapText ||
        reminderUrgency != initialReminderUrgency ||
        timerEnabled != initialTimerEnabled ||
        timerAutoLog != initialTimerAutoLog ||
        requireExactInput != initialRequireExactInput ||
        completeWhenValueLogged != initialCompleteWhenValueLogged ||
        syncChecklistWithCompletion != initialSyncChecklist ||
        selectedCategoryIds != existingCategoryIds ||
        checklistItems != existingChecklistItems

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

    val accent = HabitColorPalette.fromKey(colorKey)

    fun commitSave(conversionMode: com.meatproxy.habittracker.core.domain.engine.TypeConversionMode) {
        if (name.isBlank()) return
        val isNumericType = type.isNumeric
        val effectiveTargetMode = if (isNumericType) targetMode else TargetMode.AT_LEAST
        val parsedTarget = if (isNumericType) {
            val minTarget = if (effectiveTargetMode == TargetMode.AT_MOST) 0.0 else 0.1
            (targetValueText.toDoubleOrNull() ?: 1.0).coerceAtLeast(minTarget)
        } else {
            1.0
        }
        val parsedTol = (idealToleranceText.toDoubleOrNull() ?: 0.5).coerceAtLeast(0.0)
        val parsedStretch = if (isNumericType) {
            when (effectiveTargetMode) {
                TargetMode.AT_LEAST -> stretchValueText.toDoubleOrNull()?.takeIf { it > parsedTarget }
                TargetMode.AT_MOST -> stretchValueText.toDoubleOrNull()?.takeIf { it >= 0.0 && it < parsedTarget }
                TargetMode.IDEAL_RANGE -> null
            }
        } else {
            null
        }
        val parsedDailyCap = if (type == HabitType.QUIT) {
            dailyCapText.toDoubleOrNull()?.takeIf { it >= 0.0 }
        } else {
            null
        }
        val effectiveUnit = when {
            isNumericType -> unit.trim()
            type == HabitType.QUIT && parsedDailyCap != null -> unit.trim()
            else -> ""
        }
        val effectiveTimerEnabled = type != HabitType.QUIT && timerEnabled
        val effectiveTimerAutoLog = effectiveTimerEnabled && timerAutoLog && (
            !isNumericType || com.meatproxy.habittracker.core.domain.model.HabitTimerUnits.isTimeUnit(effectiveUnit)
        )
        val habit = Habit(
            id = habitId,
            name = name.trim(),
            description = description.trim(),
            type = if (isNumericType) HabitType.MEASURABLE else type,
            colorKey = colorKey,
            iconType = iconType,
            iconValue = iconValue,
            targetValue = parsedTarget,
            unit = effectiveUnit,
            targetMode = effectiveTargetMode,
            idealTolerance = parsedTol,
            colorPhaseMode = if (isNumericType) colorPhaseMode else ColorPhaseMode.AUTOMATIC,
            customColorStops = if (isNumericType && colorPhaseMode == ColorPhaseMode.CUSTOM_STOPS) {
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
            projectId = null,
            stretchValue = parsedStretch,
            dailyCap = parsedDailyCap,
            reminderUrgency = reminderUrgency,
            timerEnabled = effectiveTimerEnabled,
            timerAutoLog = effectiveTimerAutoLog,
            requireExactInput = isNumericType && requireExactInput,
            completeWhenValueLogged = isNumericType && requireExactInput && completeWhenValueLogged,
            syncChecklistWithCompletion = checklistItems.isNotEmpty() && type != HabitType.QUIT && syncChecklistWithCompletion,
            sortOrder = existingHabit?.sortOrder ?: 0,
            isArchived = existingHabit?.isArchived ?: false,
            createdAtEpochMs = existingHabit?.createdAtEpochMs ?: 0L,
            updatedAtEpochMs = existingHabit?.updatedAtEpochMs ?: 0L,
        )
        val orderedChecklist = checklistItems.mapIndexed { idx, item ->
            item.copy(habitId = habitId, sortOrder = idx)
        }
        onSave(habit, selectedCategoryIds.toList(), orderedChecklist, conversionMode)
        onDismiss()
    }

    fun performSave() {
        if (name.isBlank()) return
        if (existingHabit != null &&
            com.meatproxy.habittracker.core.domain.engine.HabitTypeConverter.isCrossFamilyChange(existingHabit.type, type)
        ) {
            showTypeConversionDialog = true
        } else {
            commitSave(com.meatproxy.habittracker.core.domain.engine.TypeConversionMode.CONVERT_IN_PLACE)
        }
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            EditorSheetHeader(
                title = if (existingHabit == null) "New Habit" else "Edit Habit",
                hasUnsavedChanges = hasUnsavedChanges,
                canSave = name.isNotBlank(),
                onClose = { requestClose() },
                onSave = { performSave() },
            )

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

            // Habit Type (3 clean types: Yes / No, Numeric, Quit / Abstain)
            SectionLabel("Habit Type")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    HabitType.BOOLEAN to "Yes / No",
                    HabitType.MEASURABLE to "Numeric",
                    HabitType.QUIT to "Quit / Abstain",
                ).forEach { (habitType, label) ->
                    val isSelected = if (habitType == HabitType.MEASURABLE) type.isNumeric else type == habitType
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            type = habitType
                            if (habitType == HabitType.MEASURABLE && targetValueText == "1") {
                                targetValueText = "8"
                            }
                        },
                        label = { Text(label) },
                    )
                }
            }

            if (type == HabitType.QUIT) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = dailyCapText,
                        onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d*$"))) dailyCapText = it },
                        label = { Text("Daily Cap (optional)") },
                        placeholder = { Text("Empty = strict abstinence") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unit") },
                        placeholder = { Text("e.g. cups, min") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Notification Urgency
            SectionLabel("Reminder Urgency")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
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

            // Optional Focus Timer (Pomodoro / Countdown / Stopwatch)
            if (type != HabitType.QUIT) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = strideColors.cardSurface,
                    border = BorderStroke(1.dp, strideColors.cardBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Focus Timer", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Show timer play button on the Today screen",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = strideColors.mutedText,
                                )
                            }
                            androidx.compose.material3.Switch(
                                checked = timerEnabled,
                                onCheckedChange = { enabled ->
                                    timerEnabled = enabled
                                    if (!enabled) timerAutoLog = false
                                },
                            )
                        }

                        if (timerEnabled) {
                            val unitIsTime = com.meatproxy.habittracker.core.domain.model.HabitTimerUnits.isTimeUnit(unit)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Auto-log timer to habit", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = if (type.isNumeric) {
                                            "Adds finished session duration directly into this habit"
                                        } else {
                                            "Marks this habit done when a focus session finishes"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = strideColors.mutedText,
                                    )
                                }
                                androidx.compose.material3.Switch(
                                    checked = timerAutoLog,
                                    onCheckedChange = { autoLog ->
                                        timerAutoLog = autoLog
                                        if (autoLog && type.isNumeric && !unitIsTime) {
                                            unit = "min"
                                        }
                                    },
                                )
                            }

                            if (timerAutoLog && type.isNumeric) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    listOf("sec", "min", "h").forEach { timeUnit ->
                                        FilterChip(
                                            selected = unit.equals(timeUnit, ignoreCase = true),
                                            onClick = { unit = timeUnit },
                                            label = { Text("Log in $timeUnit", style = MaterialTheme.typography.labelSmall) },
                                        )
                                    }
                                }
                                if (!com.meatproxy.habittracker.core.domain.model.HabitTimerUnits.isTimeUnit(unit)) {
                                    Text(
                                        text = "Unit must be a time unit (sec, min, or h) for auto-logging.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (type.isNumeric) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val targetFieldLabel = when (targetMode) {
                        TargetMode.AT_LEAST -> "Base Target"
                        TargetMode.AT_MOST -> "Max Limit"
                        TargetMode.IDEAL_RANGE -> "Ideal Target"
                    }
                    OutlinedTextField(
                        value = targetValueText,
                        onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d*$"))) targetValueText = it },
                        label = { Text(targetFieldLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unit") },
                        placeholder = { Text("min / h / pages / times") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf("times", "min", "h", "pages", "km", "L", "glasses").forEach { preset ->
                        FilterChip(
                            selected = unit.equals(preset, ignoreCase = true),
                            onClick = { unit = preset },
                            label = { Text(preset, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }

                if (targetMode != TargetMode.IDEAL_RANGE) {
                    OutlinedTextField(
                        value = stretchValueText,
                        onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d*$"))) stretchValueText = it },
                        label = { Text("Stretch Goal (optional)") },
                        placeholder = {
                            Text(
                                if (targetMode == TargetMode.AT_MOST) {
                                    "Stricter goal (lower than max limit)"
                                } else {
                                    "Must be higher than base target"
                                },
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Goal Evaluation Mode (At Least vs At Most vs Ideal Target where both < and > are bad)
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
                        selected = targetMode == TargetMode.AT_MOST,
                        onClick = { targetMode = TargetMode.AT_MOST },
                        label = { Text("At Most (≤ limit)") },
                    )
                    FilterChip(
                        selected = targetMode == TargetMode.IDEAL_RANGE,
                        onClick = { targetMode = TargetMode.IDEAL_RANGE },
                        label = { Text("Ideal Target (< & > bad)") },
                    )
                }
                Text(
                    text = when (targetMode) {
                        TargetMode.AT_LEAST -> "More is better — reaching or exceeding your target counts as complete."
                        TargetMode.AT_MOST -> "Less is better — starts good at 0 until you exceed your limit, and stays visible all day."
                        TargetMode.IDEAL_RANGE -> "Sweet spot — both too low AND too high are flagged as bad (e.g. 8h sleep: 5h bad, 11h also bad)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = strideColors.mutedText,
                )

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
                        if (targetMode == TargetMode.IDEAL_RANGE) {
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
                        }

                        SectionLabel("Color Phases")
                        val phaseOptions = listOf(
                            ColorPhaseMode.AUTOMATIC to "App Default (${colorPhaseContext.defaultPreset.displayName})",
                            ColorPhaseMode.CLASSIC_RED_GREEN to "Classic Red → Green",
                            ColorPhaseMode.HABIT_ACCENT to "Habit Accent",
                            ColorPhaseMode.THEME_COLOR to "Main Theme Color",
                            ColorPhaseMode.SLEEP_SPECTRUM to "Under / Over",
                            ColorPhaseMode.OCEAN_DEPTH to "Ocean Depth",
                            ColorPhaseMode.SUNSET_WARM to "Sunset Warm",
                            ColorPhaseMode.CUSTOM_STOPS to "Advanced (Exact Stops)",
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(phaseOptions, key = { it.first.name }) { (modeOption, label) ->
                                FilterChip(
                                    selected = colorPhaseMode == modeOption,
                                    onClick = {
                                        colorPhaseMode = modeOption
                                        if (modeOption == ColorPhaseMode.CUSTOM_STOPS && customStops.isEmpty()) {
                                            customStops = ColorPhaseEngine.defaultCustomStopsFor(
                                                targetValue = targetValueText.toDoubleOrNull() ?: 8.0,
                                                unit = unit,
                                                targetMode = targetMode,
                                            )
                                        }
                                    },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                )
                            }
                        }

                        val previewHabit = Habit(
                            id = "preview",
                            name = name,
                            type = type,
                            colorKey = colorKey,
                            targetValue = (targetValueText.toDoubleOrNull() ?: 8.0).coerceAtLeast(
                                if (targetMode == TargetMode.AT_MOST) 0.0 else 0.1,
                            ),
                            unit = unit,
                            targetMode = targetMode,
                            idealTolerance = idealToleranceText.toDoubleOrNull() ?: 0.5,
                            colorPhaseMode = colorPhaseMode,
                            customColorStops = customStops,
                        )
                        ColorPhaseLegendRow(
                            items = ColorPhaseEngine.buildLegend(previewHabit, colorPhaseContext),
                        )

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

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = strideColors.cardSurface,
                    border = BorderStroke(1.dp, strideColors.cardBorder),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Always ask for exact value", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Hides +1 / -1 steppers and opens direct number input (great for Sleep, Weight, or once-a-day values)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = strideColors.mutedText,
                                )
                            }
                            androidx.compose.material3.Switch(
                                checked = requireExactInput,
                                onCheckedChange = {
                                    requireExactInput = it
                                    if (!it) completeWhenValueLogged = false
                                },
                            )
                        }
                        if (requireExactInput) {
                            androidx.compose.material3.HorizontalDivider(color = strideColors.cardBorder)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Log as complete when daily value is set",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = "Marks this habit done for the day once any value is logged (hides in Today & widgets), even if under or over target",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = strideColors.mutedText,
                                    )
                                }
                                androidx.compose.material3.Switch(
                                    checked = completeWhenValueLogged,
                                    onCheckedChange = { completeWhenValueLogged = it },
                                )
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
                    agendaTimePresets.morningMinutes to "Morning (${agendaTimePresets.formatMinutes(agendaTimePresets.morningMinutes)})",
                    agendaTimePresets.afternoonMinutes to "Afternoon (${agendaTimePresets.formatMinutes(agendaTimePresets.afternoonMinutes)})",
                    agendaTimePresets.eveningMinutes to "Evening (${agendaTimePresets.formatMinutes(agendaTimePresets.eveningMinutes)})",
                    agendaTimePresets.nightMinutes to "Night (${agendaTimePresets.formatMinutes(agendaTimePresets.nightMinutes)})",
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

                if (checklistItems.isNotEmpty() && type != HabitType.QUIT) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = strideColors.cardSurface,
                        border = BorderStroke(1.dp, strideColors.cardBorder),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Sync checklist & habit completion",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = "All steps done → marks habit done; marking habit done → checks all steps",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = strideColors.mutedText,
                                )
                            }
                            androidx.compose.material3.Switch(
                                checked = syncChecklistWithCompletion,
                                onCheckedChange = { syncChecklistWithCompletion = it },
                            )
                        }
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

            // Unified Tags (scalable horizontal strip with optional full expand)
            var expandAllHabitTags by remember { mutableStateOf(false) }
            val orderedTags = remember(allCategories, selectedCategoryIds) {
                allCategories.sortedByDescending { selectedCategoryIds.contains(it.id) }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SectionLabel(
                    if (selectedCategoryIds.isEmpty()) "Tags" else "Tags (${selectedCategoryIds.size} selected)",
                )
                if (allCategories.size > 6) {
                    TextButton(onClick = { expandAllHabitTags = !expandAllHabitTags }) {
                        Text(
                            text = if (expandAllHabitTags) "Compact" else "Show all (${allCategories.size})",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
            if (expandAllHabitTags) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    orderedTags.forEach { cat ->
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
                            label = { Text("#${cat.name}", maxLines = 1) },
                        )
                    }
                    FilterChip(
                        selected = false,
                        onClick = { showNewCategoryDialog = true },
                        leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("New Tag") },
                    )
                }
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "new_tag_action") {
                        FilterChip(
                            selected = false,
                            onClick = { showNewCategoryDialog = true },
                            leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("New Tag") },
                        )
                    }
                    items(orderedTags, key = { it.id }) { cat ->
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
                            label = { Text("#${cat.name}", maxLines = 1) },
                        )
                    }
                }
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

    if (showTypeConversionDialog && existingHabit != null) {
        val involvesQuit = com.meatproxy.habittracker.core.domain.engine.HabitTypeConverter.involvesQuit(existingHabit.type, type)
        val newTargetLabel = "${targetValueText.ifBlank { "1" }} ${unit.trim()}".trim()
        val message = when {
            involvesQuit ->
                "Changing to or from Quit / Abstain maps clean days and missed/relapse days so your streak history stays intact. You can also archive the old habit and start fresh."
            existingHabit.type == HabitType.BOOLEAN && type.isNumeric ->
                "Existing completed days will be scaled to $newTargetLabel so your history and streaks stay green."
            else ->
                "Days that met your previous target will stay checked; partial days below target will be cleared."
        }
        AlertDialog(
            onDismissRequest = { showTypeConversionDialog = false },
            title = { Text("Convert Habit Type?") },
            text = { Text(message) },
            confirmButton = {
                Button(
                    onClick = {
                        showTypeConversionDialog = false
                        commitSave(com.meatproxy.habittracker.core.domain.engine.TypeConversionMode.CONVERT_IN_PLACE)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(if (involvesQuit) "Convert & Keep" else "Convert & Save", color = Color.White)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (involvesQuit) {
                        TextButton(
                            onClick = {
                                showTypeConversionDialog = false
                                commitSave(com.meatproxy.habittracker.core.domain.engine.TypeConversionMode.ARCHIVE_AND_CREATE_NEW)
                            },
                        ) { Text("Archive & New") }
                    }
                    TextButton(onClick = { showTypeConversionDialog = false }) { Text("Cancel") }
                }
            },
        )
    }

    if (showUnsavedDialog) {
        UnsavedChangesDialog(
            canSave = name.isNotBlank(),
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

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = StrideThemeTokens.colors.mutedText,
    )
}
