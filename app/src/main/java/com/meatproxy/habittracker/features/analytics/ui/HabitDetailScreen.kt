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
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.meatproxy.habittracker.core.designsystem.components.HabitIconBadge
import com.meatproxy.habittracker.core.designsystem.components.StrideHaptics
import com.meatproxy.habittracker.core.designsystem.palette.HabitColorPalette
import com.meatproxy.habittracker.core.designsystem.theme.StrideThemeTokens
import com.meatproxy.habittracker.core.domain.engine.ColorPhaseEngine
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitType
import com.meatproxy.habittracker.core.domain.model.TargetMode
import com.meatproxy.habittracker.features.analytics.domain.MonthlyBarPoint
import com.meatproxy.habittracker.features.analytics.share.ShareCardRenderer
import com.meatproxy.habittracker.features.habits.ui.components.ColorPhaseLegendRow
import com.meatproxy.habittracker.features.habits.ui.components.NumericLogDialog
import com.meatproxy.habittracker.features.habits.ui.components.YearHeatmapCanvas
import com.meatproxy.habittracker.features.habits.ui.components.formatNumber
import java.time.DayOfWeek
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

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
    val context = LocalContext.current
    val view = LocalView.current
    val systemDark = isSystemInDarkTheme()

    var numericBackfillEpochDay by remember { mutableStateOf<Long?>(null) }
    val monthFormatter = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }
    val shortDateFormatter = remember { DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()) }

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
                    IconButton(
                        onClick = {
                            val file = ShareCardRenderer.renderHabitCard(
                                context = context,
                                habit = habit,
                                streak = state.streak,
                                heatmapWeeks = state.heatmapWeeks,
                                averageValue = state.averageValue,
                                themeMode = state.preferences.themeMode,
                                systemDark = systemDark,
                            )
                            ShareCardRenderer.sharePng(context, file, "Share ${habit.name} Card")
                        },
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share PNG card")
                    }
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
                        if (habit.targetMode == TargetMode.IDEAL_RANGE) {
                            Spacer(Modifier.height(8.dp))
                            ColorPhaseLegendRow(items = ColorPhaseEngine.buildLegend(habit))
                        }
                    }
                }
            }

            // 3. Interactive Backfill Calendar
            item(key = "calendar") {
                val canNext = state.selectedMonth.isBefore(YearMonth.from(state.today))
                val weekDaysOrdered = remember(state.preferences.firstDayOfWeek) {
                    val startVal = state.preferences.firstDayOfWeek.value
                    List(7) { offset -> DayOfWeek.of(((startVal - 1 + offset) % 7) + 1) }
                }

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
                                    text = "Tap any day to backfill · Long-press for rest day",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = strideColors.mutedText,
                                )
                            }
                            IconButton(onClick = viewModel::nextMonth, enabled = canNext) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month")
                            }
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
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(bg)
                                                    .then(
                                                        if (cell.isToday) {
                                                            Modifier.border(1.5.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(10.dp))
                                                        } else {
                                                            Modifier
                                                        },
                                                    )
                                                    .combinedClickable(
                                                        enabled = !cell.isFuture,
                                                        onClick = {
                                                            if (habit.type == HabitType.MEASURABLE || habit.type == HabitType.COUNTED) {
                                                                numericBackfillEpochDay = cell.epochDay
                                                            } else {
                                                                if (state.preferences.hapticsEnabled) StrideHaptics.performCheckIn(view)
                                                                viewModel.toggleDate(habit, cell.epochDay)
                                                            }
                                                        },
                                                        onLongClick = {
                                                            if (state.preferences.hapticsEnabled) StrideHaptics.performTick(view)
                                                            viewModel.toggleFreeDayForDate(habit, cell.epochDay)
                                                        },
                                                    ),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(
                                                        text = "${cell.dayOfMonth}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = if (cell.isToday) FontWeight.Bold else FontWeight.Medium,
                                                        color = when {
                                                            cell.isFuture -> strideColors.mutedText.copy(alpha = 0.4f)
                                                            cell.isRelapse || cell.ratio >= 0.7f -> Color.White
                                                            else -> MaterialTheme.colorScheme.onSurface
                                                        },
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
                                            }
                                        }
                                    }
                                }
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
            isFreeDay = existing?.status == com.meatproxy.habittracker.core.domain.model.CompletionStatus.SKIPPED_FREE_DAY,
            onConfirmValue = { v -> viewModel.setNumericValueForDate(habit, targetDay, v) },
            onToggleFreeDay = { viewModel.toggleFreeDayForDate(habit, targetDay) },
            onDismiss = { numericBackfillEpochDay = null },
        )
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
