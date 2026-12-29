package com.meatproxy.habittracker.features.analytics.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.meatproxy.habittracker.core.designsystem.components.HabitIconBadge
import com.meatproxy.habittracker.core.designsystem.components.StrideHaptics
import com.meatproxy.habittracker.core.designsystem.palette.HabitColorPalette
import com.meatproxy.habittracker.core.designsystem.theme.StrideThemeTokens
import com.meatproxy.habittracker.core.domain.engine.ColorPhaseContext
import com.meatproxy.habittracker.core.domain.engine.ColorPhaseEngine
import com.meatproxy.habittracker.core.domain.engine.NumericEvaluationGrade
import com.meatproxy.habittracker.core.domain.engine.ScheduleEngine
import com.meatproxy.habittracker.core.domain.model.ChecklistItem
import com.meatproxy.habittracker.core.domain.model.CompletionStatus
import com.meatproxy.habittracker.core.domain.model.DayScheduleState
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitCompletion
import com.meatproxy.habittracker.core.domain.model.HabitType
import com.meatproxy.habittracker.core.domain.model.JournalEntry
import com.meatproxy.habittracker.core.domain.model.TargetMode
import com.meatproxy.habittracker.features.analytics.domain.MonthlyBarPoint
import com.meatproxy.habittracker.features.habits.ui.components.ColorPhaseLegendRow
import com.meatproxy.habittracker.features.habits.ui.components.NumericLogDialog
import com.meatproxy.habittracker.features.habits.ui.components.YearHeatmapCanvas
import com.meatproxy.habittracker.features.habits.ui.components.formatNumber
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

private enum class MonthlyCalendarMode {
    INFO,
    BACKFILL,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HabitDetailScreen(
    habitId: String,
    onBack: () -> Unit,
    onEditHabit: (Habit) -> Unit,
    onOpenJournalComposer: (Habit, Long) -> Unit,
    viewModel: HabitDetailViewModel = hiltViewModel(),
) {
    LaunchedEffect(habitId) { viewModel.loadHabit(habitId) }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val habit = state.habit ?: return
    val strideColors = StrideThemeTokens.colors
    val accent = HabitColorPalette.fromKey(habit.colorKey)
    val view = LocalView.current

    var numericBackfillEpochDay by remember { mutableStateOf<Long?>(null) }
    var calendarMode by remember(habitId) { mutableStateOf(MonthlyCalendarMode.INFO) }
    var selectedInfoEpochDay by remember(habitId, state.selectedMonth) {
        val currentMonth = YearMonth.from(state.today)
        mutableStateOf(
            if (state.selectedMonth == currentMonth) state.today.toEpochDay() else null,
        )
    }
    val detailPhaseContext = remember(state.preferences, strideColors.isDark) {
        ColorPhaseContext(
            defaultPreset = state.preferences.colorPhasePreset,
            themeAccentHex = state.preferences.themeMode.resolvedThemeAccentHex(strideColors.isDark),
            applyToAtLeast = state.preferences.applyColorPhaseToAtLeast,
            isDark = strideColors.isDark,
        )
    }
    val monthFormatter = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }
    val shortDateFormatter = remember { DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()) }
    val fullDayFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault()) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HabitIconBadge(
                            iconType = habit.iconType,
                            iconValue = habit.iconValue,
                            accentColor = accent.primary,
                            size = 32.dp,
                            cornerRadius = 9.dp,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(habit.name, style = MaterialTheme.typography.titleLarge)
                    }
                },
                actions = {
                    IconButton(onClick = { onEditHabit(habit) }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit habit")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Key Stats 2x2 Grid
            item(key = "stats") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatCard(
                            label = "Current Streak",
                            value = "${state.streak.currentStreak}d",
                            accentColor = accent.primary,
                            modifier = Modifier.weight(1f),
                        )
                        StatCard(
                            label = "Best Streak",
                            value = "${state.streak.bestStreak}d",
                            accentColor = accent.primary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatCard(
                            label = "Total Completions",
                            value = "${state.streak.totalCompletions}",
                            accentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        StatCard(
                            label = if (state.averageValue != null) "Avg · Consistency" else "Consistency",
                            value = if (state.averageValue != null) {
                                "${formatNumber(state.averageValue!!)}${habit.unit} · ${state.streak.consistencyPercent.roundToInt()}%"
                            } else {
                                "${state.streak.consistencyPercent.roundToInt()}%"
                            },
                            accentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Streak Goal Progress
                    val goal = habit.streakGoal
                    if (goal != null && goal > 0) {
                        val goalProgress = (state.streak.currentStreak.toFloat() / goal).coerceIn(0f, 1f)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = strideColors.cardSurface,
                            border = BorderStroke(1.dp, strideColors.cardBorder),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("Streak Goal", style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        "${state.streak.currentStreak} / $goal days",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = accent.primary,
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { goalProgress },
                                    color = accent.primary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                )
                            }
                        }
                    }
                }
            }

            // 2. Full 52-Week Heatmap
            item(key = "heatmap") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = strideColors.cardSurface,
                    border = BorderStroke(1.dp, strideColors.cardBorder),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Year Heatmap", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(10.dp))
                        YearHeatmapCanvas(weeks = state.heatmapWeeks, accentColor = accent)
                        if (ColorPhaseEngine.shouldShowLegend(habit, detailPhaseContext)) {
                            Spacer(Modifier.height(8.dp))
                            ColorPhaseLegendRow(items = ColorPhaseEngine.buildLegend(habit, detailPhaseContext))
                        }
                    }
                }
            }

            // 3. Interactive Monthly Calendar (Toggleable Info / Backfill Mode)
            item(key = "calendar") {
                val canNext = state.selectedMonth.isBefore(YearMonth.from(state.today))
                val weekDaysOrdered = remember(state.preferences.firstDayOfWeek) {
                    val startVal = state.preferences.firstDayOfWeek.value
                    List(7) { offset -> DayOfWeek.of(((startVal - 1 + offset) % 7) + 1) }
                }
                val isNumericLike = habit.type.isNumeric || (habit.type == HabitType.QUIT && habit.dailyCap != null)

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = strideColors.cardSurface,
                    border = BorderStroke(1.dp, strideColors.cardBorder),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            IconButton(onClick = viewModel::previousMonth) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month")
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = state.selectedMonth.format(monthFormatter),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = if (calendarMode == MonthlyCalendarMode.INFO) {
                                        "Tap any day to view info"
                                    } else {
                                        "Tap any day to backfill"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = strideColors.mutedText,
                                )
                            }
                            IconButton(onClick = viewModel::nextMonth, enabled = canNext) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month")
                            }
                        }

                        // Mode toggle: Info vs Backfill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilterChip(
                                selected = calendarMode == MonthlyCalendarMode.INFO,
                                onClick = {
                                    calendarMode = MonthlyCalendarMode.INFO
                                    if (selectedInfoEpochDay == null && state.selectedMonth == YearMonth.from(state.today)) {
                                        selectedInfoEpochDay = state.today.toEpochDay()
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                label = { Text("Day Info") },
                            )
                            FilterChip(
                                selected = calendarMode == MonthlyCalendarMode.BACKFILL,
                                onClick = { calendarMode = MonthlyCalendarMode.BACKFILL },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.EditCalendar,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                label = { Text("Backfill") },
                            )
                        }

                        Spacer(Modifier.height(8.dp))

                        // Weekday headers
                        Row(modifier = Modifier.fillMaxWidth()) {
                            weekDaysOrdered.forEach { dow ->
                                Text(
                                    text = dow.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = strideColors.mutedText,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        // 7-column interactive calendar rows
                        val rows = state.monthCells.chunked(7)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            rows.forEach { rowCells ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    for (i in 0 until 7) {
                                        val cell = rowCells.getOrNull(i)
                                        if (cell == null || cell.dayOfMonth == null || cell.epochDay == null) {
                                            Spacer(Modifier.weight(1f).aspectRatio(1f))
                                        } else {
                                            val bg = when {
                                                cell.isFuture -> Color.Transparent
                                                cell.isRelapse -> strideColors.relapseColor
                                                cell.overrideColorHex != null -> Color(cell.overrideColorHex)
                                                cell.ratio > 0f -> accent.tileColor(cell.ratio, strideColors.emptyTile, strideColors.isDark)
                                                else -> strideColors.emptyTile
                                            }
                                            val isSelectedInfo = calendarMode == MonthlyCalendarMode.INFO &&
                                                selectedInfoEpochDay == cell.epochDay
                                            val hasJournal = state.journalEntriesByDay[cell.epochDay]?.isNotEmpty() == true
                                            val borderMod = when {
                                                isSelectedInfo -> Modifier.border(2.dp, accent.primary, RoundedCornerShape(10.dp))
                                                cell.isToday -> Modifier.border(1.5.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(10.dp))
                                                else -> Modifier
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(bg)
                                                    .then(borderMod)
                                                    .combinedClickable(
                                                        enabled = !cell.isFuture,
                                                        onClick = {
                                                            if (calendarMode == MonthlyCalendarMode.INFO) {
                                                                if (state.preferences.hapticsEnabled) StrideHaptics.performTick(view)
                                                                selectedInfoEpochDay = cell.epochDay
                                                            } else {
                                                                if (isNumericLike) {
                                                                    numericBackfillEpochDay = cell.epochDay
                                                                } else {
                                                                    if (state.preferences.hapticsEnabled) StrideHaptics.performCheckIn(view)
                                                                    viewModel.toggleDate(habit, cell.epochDay)
                                                                }
                                                            }
                                                        },
                                                        onLongClick = {
                                                            if (state.preferences.hapticsEnabled) StrideHaptics.performTick(view)
                                                            calendarMode = MonthlyCalendarMode.INFO
                                                            selectedInfoEpochDay = cell.epochDay
                                                        },
                                                    ),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                val textColor = when {
                                                    cell.isFuture -> strideColors.mutedText.copy(alpha = 0.4f)
                                                    cell.isRelapse -> Color.White
                                                    cell.overrideColorHex != null || cell.ratio >= 0.55f ->
                                                        if (Color(bg.value).luminance() > 0.36f) {
                                                            Color(0xFF09090B)
                                                        } else {
                                                            Color.White
                                                        }
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                }
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(
                                                        text = "${cell.dayOfMonth}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = if (cell.isToday || isSelectedInfo) FontWeight.Bold else FontWeight.Medium,
                                                        color = textColor,
                                                    )
                                                    if (cell.isFreeDay && cell.ratio <= 0f && !cell.isRelapse && !cell.isFuture) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(4.dp)
                                                                .clip(CircleShape)
                                                                .background(strideColors.freeDayDot),
                                                        )
                                                    }
                                                }
                                                if (hasJournal && !cell.isFuture) {
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .padding(3.dp)
                                                            .size(5.dp)
                                                            .clip(CircleShape)
                                                            .background(textColor.copy(alpha = 0.85f)),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Selected Day Info Panel (shown in Day Info mode)
                        if (calendarMode == MonthlyCalendarMode.INFO) {
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(color = strideColors.cardBorder)
                            Spacer(Modifier.height(12.dp))

                            val infoDay = selectedInfoEpochDay
                            if (infoDay == null) {
                                Text(
                                    text = "Tap any day above to see completion status, exact numbers, checklist, and journal notes.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = strideColors.mutedText,
                                )
                            } else {
                                SelectedDayInfoSection(
                                    habit = habit,
                                    epochDay = infoDay,
                                    today = state.today,
                                    firstDayOfWeek = state.preferences.firstDayOfWeek,
                                    completionsByDay = state.completionsByDay,
                                    checklistItems = state.checklistItems,
                                    checklistDayCompletions = state.checklistCompletionsByDay[infoDay].orEmpty(),
                                    journalEntries = state.journalEntriesByDay[infoDay].orEmpty(),
                                    colorPhaseContext = detailPhaseContext,
                                    accentColor = accent.primary,
                                    dateFormatter = fullDayFormatter,
                                    onEditDayLog = {
                                        if (isNumericLike) {
                                            numericBackfillEpochDay = infoDay
                                        } else {
                                            if (state.preferences.hapticsEnabled) StrideHaptics.performCheckIn(view)
                                            viewModel.toggleDate(habit, infoDay)
                                        }
                                    },
                                    onToggleChecklistItem = { itemId, currentlyDone ->
                                        if (state.preferences.hapticsEnabled) StrideHaptics.performTick(view)
                                        viewModel.toggleChecklistItemForDate(itemId, infoDay, currentlyDone)
                                    },
                                    onAddJournalForDay = { onOpenJournalComposer(habit, infoDay) },
                                    thumbnailFile = viewModel::thumbnailFile,
                                )
                            }
                        }
                    }
                }
            }

            // 4. Monthly Completion Bar Chart
            item(key = "monthly_chart") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = strideColors.cardSurface,
                    border = BorderStroke(1.dp, strideColors.cardBorder),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Monthly Completions", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(12.dp))
                        MonthlyBarChart(
                            bars = state.monthlyBars,
                            accentColor = accent.primary,
                            trackColor = strideColors.emptyTile,
                        )
                    }
                }
            }

            // 5. Inline Journey Journal
            item(key = "journal_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Journey Journal (${state.journalEntries.size})", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(
                        onClick = { onOpenJournalComposer(habit, state.today.toEpochDay()) },
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Note")
                    }
                }
            }

            if (state.journalEntries.isEmpty()) {
                item(key = "journal_empty") {
                    Text(
                        text = "No journal notes for this habit yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = strideColors.mutedText,
                    )
                }
            } else {
                items(state.journalEntries, key = { it.id }) { entry ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = strideColors.cardSurface,
                        border = BorderStroke(1.dp, strideColors.cardBorder),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = buildString {
                                        append(entry.date.format(shortDateFormatter))
                                        entry.moodTag?.let { append(" · $it") }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = strideColors.mutedText,
                                )
                                IconButton(
                                    onClick = { viewModel.deleteJournalEntry(entry) },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = strideColors.mutedText, modifier = Modifier.size(16.dp))
                                }
                            }
                            if (entry.noteMarkdown.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(entry.noteMarkdown, style = MaterialTheme.typography.bodyMedium)
                            }
                            if (entry.photos.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(entry.photos, key = { it.id }) { photo ->
                                        AsyncImage(
                                            model = viewModel.thumbnailFile(photo.thumbnailFileName),
                                            contentDescription = "Journal photo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(72.dp)
                                                .clip(RoundedCornerShape(10.dp)),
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

    numericBackfillEpochDay?.let { targetDay ->
        val existing = state.completionsByDay[targetDay]
        NumericLogDialog(
            habit = habit,
            currentValue = existing?.value ?: 0.0,
            hasExistingLog = existing != null && existing.status != CompletionStatus.SKIPPED_FREE_DAY,
            colorPhaseContext = detailPhaseContext,
            onConfirmValue = { v -> viewModel.setNumericValueForDate(habit, targetDay, v) },
            onClearValue = { viewModel.clearNumericValueForDate(habit, targetDay) },
            onDismiss = { numericBackfillEpochDay = null },
        )
    }
}

@Composable
private fun SelectedDayInfoSection(
    habit: Habit,
    epochDay: Long,
    today: LocalDate,
    firstDayOfWeek: DayOfWeek,
    completionsByDay: Map<Long, HabitCompletion>,
    checklistItems: List<ChecklistItem>,
    checklistDayCompletions: Map<String, Boolean>,
    journalEntries: List<JournalEntry>,
    colorPhaseContext: ColorPhaseContext,
    accentColor: Color,
    dateFormatter: DateTimeFormatter,
    onEditDayLog: () -> Unit,
    onToggleChecklistItem: (String, Boolean) -> Unit,
    onAddJournalForDay: () -> Unit,
    thumbnailFile: (String) -> File,
) {
    val strideColors = StrideThemeTokens.colors
    val date = LocalDate.ofEpochDay(epochDay)
    val completion = completionsByDay[epochDay]
    val dayState = ScheduleEngine.dayState(habit, date, completionsByDay, firstDayOfWeek)
    val isFulfilled = ScheduleEngine.isDayFulfilled(habit, date, completion)
    val isToday = date == today
    val isRelapse = completion?.status == CompletionStatus.RELAPSE
    val hasExplicitLog = completion != null && completion.status != CompletionStatus.SKIPPED_FREE_DAY
    val isAtMostActive = habit.type.isNumeric && habit.targetMode == TargetMode.AT_MOST && dayState != DayScheduleState.BEFORE_START

    val statusText: String
    val statusColor: Color
    when {
        dayState == DayScheduleState.BEFORE_START -> {
            statusText = "Before habit start"
            statusColor = strideColors.mutedText
        }
        isRelapse -> {
            statusText = "Relapse"
            statusColor = strideColors.relapseColor
        }
        habit.type == HabitType.QUIT -> {
            statusText = "Clean"
            statusColor = accentColor
        }
        habit.type.isNumeric && (hasExplicitLog || isAtMostActive) -> {
            val effectiveVal = completion?.value ?: 0.0
            val fb = ColorPhaseEngine.evaluateFeedback(habit, effectiveVal)
            val resolvedHex = ColorPhaseEngine.resolveColorHex(habit, effectiveVal, colorPhaseContext)
            statusText = if (isFulfilled) "Done · ${fb.label}" else fb.label
            statusColor = when {
                resolvedHex != null -> Color(resolvedHex)
                fb.grade == NumericEvaluationGrade.BAD -> MaterialTheme.colorScheme.error
                fb.grade == NumericEvaluationGrade.WARNING -> Color(0xFFD97706)
                isFulfilled -> accentColor
                else -> strideColors.mutedText
            }
        }
        isFulfilled -> {
            statusText = "Done"
            statusColor = accentColor
        }
        dayState == DayScheduleState.FREE_REST_DAY -> {
            statusText = "Off-schedule day"
            statusColor = strideColors.mutedText
        }
        isToday -> {
            statusText = "Pending"
            statusColor = strideColors.mutedText
        }
        else -> {
            statusText = "Missed"
            statusColor = MaterialTheme.colorScheme.error
        }
    }
    val statusTextColor = if (!strideColors.isDark && statusColor.luminance() > 0.55f) {
        MaterialTheme.colorScheme.onSurface
    } else {
        statusColor
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Date & quick edit button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = date.format(dateFormatter),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusColor),
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = statusTextColor,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            OutlinedButton(
                onClick = onEditDayLog,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            ) {
                val actionLabel = when {
                    habit.type.isNumeric || (habit.type == HabitType.QUIT && habit.dailyCap != null) ->
                        if (hasExplicitLog) "Edit" else "Log"
                    habit.type == HabitType.QUIT -> if (isRelapse) "Mark Clean" else "Log Relapse"
                    else -> if (isFulfilled) "Undo" else "Mark Done"
                }
                Text(actionLabel, style = MaterialTheme.typography.labelMedium)
            }
        }

        // Exact numeric details (for measured habits or Quit with daily cap)
        if (habit.type.isNumeric || (habit.type == HabitType.QUIT && habit.dailyCap != null)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    val unitSuffix = habit.unit.trim().let { if (it.isEmpty()) "" else " $it" }
                    val valueLine = when {
                        hasExplicitLog -> "${formatNumber(completion!!.value)}$unitSuffix"
                        isAtMostActive -> "0$unitSuffix (no usage logged)"
                        else -> "No value logged"
                    }
                    val targetLine = when {
                        habit.type == HabitType.QUIT && habit.dailyCap != null ->
                            "Daily cap: ≤ ${formatNumber(habit.dailyCap)}$unitSuffix"
                        habit.targetMode == TargetMode.AT_MOST ->
                            "Limit: ≤ ${formatNumber(habit.targetValue)}$unitSuffix"
                        habit.targetMode == TargetMode.IDEAL_RANGE ->
                            "Ideal target: ${formatNumber(habit.targetValue)} ± ${formatNumber(habit.idealTolerance)}$unitSuffix"
                        else -> "Target: ≥ ${formatNumber(habit.targetValue)}$unitSuffix"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = valueLine,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        if (hasExplicitLog && ScheduleEngine.isStretchMet(habit, completion!!.value)) {
                            Text(
                                text = "★ Stretch",
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    Text(
                        text = targetLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = strideColors.mutedText,
                    )
                }
            }
        }

        // Sub-checklist state for this day
        if (checklistItems.isNotEmpty()) {
            val doneCount = checklistItems.count { checklistDayCompletions[it.id] == true }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Checklist ($doneCount/${checklistItems.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = strideColors.mutedText,
                    )
                    if (habit.syncChecklistWithCompletion) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Synced",
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor,
                            )
                        }
                    }
                }
                checklistItems.forEach { item ->
                    val checked = checklistDayCompletions[item.id] == true
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { onToggleChecklistItem(item.id, checked) },
                        )
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.bodySmall,
                            textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                            color = if (checked) strideColors.mutedText else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        // Daily Journal for this day
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Daily Journal",
                    style = MaterialTheme.typography.labelLarge,
                    color = strideColors.mutedText,
                )
                TextButton(
                    onClick = onAddJournalForDay,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Note", style = MaterialTheme.typography.labelMedium)
                }
            }
            if (journalEntries.isEmpty()) {
                Text(
                    text = "No journal note for this day.",
                    style = MaterialTheme.typography.bodySmall,
                    color = strideColors.mutedText,
                )
            } else {
                journalEntries.forEach { entry ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            entry.moodTag?.takeIf { it.isNotBlank() }?.let { tag ->
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accentColor,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            if (entry.noteMarkdown.isNotBlank()) {
                                Text(
                                    text = entry.noteMarkdown,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            if (entry.photos.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(entry.photos, key = { it.id }) { photo ->
                                        AsyncImage(
                                            model = thumbnailFile(photo.thumbnailFileName),
                                            contentDescription = "Journal photo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(RoundedCornerShape(8.dp)),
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

@Composable
private fun StatCard(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val strideColors = StrideThemeTokens.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = strideColors.cardSurface,
        border = BorderStroke(1.dp, strideColors.cardBorder),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = strideColors.mutedText)
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accentColor,
            )
        }
    }
}

@Composable
private fun MonthlyBarChart(
    bars: List<MonthlyBarPoint>,
    accentColor: Color,
    trackColor: Color,
) {
    val mutedText = StrideThemeTokens.colors.mutedText
    val maxVal = (bars.maxOfOrNull { it.completedDays } ?: 1).coerceAtLeast(1)

    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp),
        ) {
            if (bars.isEmpty()) return@Canvas
            val slotW = size.width / bars.size
            val barW = (slotW * 0.52f).coerceAtMost(32.dp.toPx())
            val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())

            bars.forEachIndexed { idx, point ->
                val x = idx * slotW + (slotW - barW) / 2f
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 0f),
                    size = Size(barW, size.height),
                    cornerRadius = corner,
                )
                val barH = (point.completedDays.toFloat() / maxVal) * size.height
                if (barH > 0f) {
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(x, size.height - barH),
                        size = Size(barW, barH),
                        cornerRadius = corner,
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            bars.forEach { point ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "${point.completedDays}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = point.yearMonth.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedText,
                    )
                }
            }
        }
    }
}
