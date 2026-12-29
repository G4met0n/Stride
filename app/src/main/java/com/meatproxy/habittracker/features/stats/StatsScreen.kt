package com.meatproxy.habittracker.features.stats

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meatproxy.habittracker.core.designsystem.components.HabitIconBadge
import com.meatproxy.habittracker.core.designsystem.palette.HabitColorPalette
import com.meatproxy.habittracker.core.designsystem.theme.StrideThemeTokens
import com.meatproxy.habittracker.features.habits.ui.components.YearHeatmapCanvas
import kotlin.math.roundToInt

@Composable
fun StatsScreen(
    onOpenHabitDetail: (String) -> Unit,
    onOpenJournal: () -> Unit,
    viewModel: StatsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strideColors = StrideThemeTokens.colors
    val emerald = HabitColorPalette.fromKey("emerald")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header + Journal shortcut
        item(key = "stats-top") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Analytics & Streaks", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                OutlinedButton(
                    onClick = onOpenJournal,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Rounded.AutoStories, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Journal")
                }
            }
        }

        // 2x2 Summary KPIs
        item(key = "stats-kpis") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiCard("Top Active Streak", "${state.topCurrentStreak}d", Modifier.weight(1f))
                    KpiCard("All-Time Best", "${state.allTimeBestStreak}d", Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiCard("Avg Consistency", "${state.avgConsistencyPercent.roundToInt()}%", Modifier.weight(1f))
                    KpiCard("Focus Hours", "%.1fh".format(state.totalFocusHours), Modifier.weight(1f))
                }
            }
        }

        // Combined Activity Heatmap (Yearly / Monthly toggle)
        item(key = "stats-heatmap") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = strideColors.cardSurface,
                border = BorderStroke(1.dp, strideColors.cardBorder),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Combined Daily Activity", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Habits + Tasks (${state.completedTasksCount} done) + Focus",
                                style = MaterialTheme.typography.labelSmall,
                                color = strideColors.mutedText,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            HeatmapSpan.entries.forEach { span ->
                                FilterChip(
                                    selected = state.heatmapSpan == span,
                                    onClick = { viewModel.setHeatmapSpan(span) },
                                    label = { Text(span.label, style = MaterialTheme.typography.labelSmall) },
                                )
                            }
                        }
                    }
                    if (state.combinedHeatmapWeeks.isNotEmpty()) {
                        YearHeatmapCanvas(
                            weeks = state.combinedHeatmapWeeks,
                            accentColor = emerald,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        // Time-of-Day Completion Distribution Chart (0..23h)
        item(key = "stats-tod") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = strideColors.cardSurface,
                border = BorderStroke(1.dp, strideColors.cardBorder),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Time-of-Day Completions", style = MaterialTheme.typography.titleMedium)
                    val maxVal = (state.hourlyDistribution.maxOrNull() ?: 1).coerceAtLeast(1)
                    val barColor = MaterialTheme.colorScheme.secondary
                    val trackColor = strideColors.emptyTile
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp),
                    ) {
                        val count = 24
                        val gap = 3.dp.toPx()
                        val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
                        state.hourlyDistribution.forEachIndexed { idx, value ->
                            val x = idx * (barW + gap)
                            val frac = (value.toFloat() / maxVal).coerceIn(0f, 1f)
                            val h = (size.height * frac).coerceAtLeast(if (value > 0) 6.dp.toPx() else 3.dp.toPx())
                            drawRoundRect(
                                color = if (value > 0) barColor else trackColor,
                                topLeft = Offset(x, size.height - h),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        listOf("00h", "06h", "12h", "18h", "23h").forEach { lbl ->
                            Text(lbl, style = MaterialTheme.typography.labelSmall, color = strideColors.mutedText)
                        }
                    }
                }
            }
        }

        // Focus Hours by Tag
        if (state.focusByTag.isNotEmpty()) {
            item(key = "stats-focus-breakdown") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = strideColors.cardSurface,
                    border = BorderStroke(1.dp, strideColors.cardBorder),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Focus Hours by Tag", style = MaterialTheme.typography.titleMedium)
                        state.focusByTag.take(8).forEach { (name, hours) ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("#$name", style = MaterialTheme.typography.bodyMedium)
                                Text("%.2fh".format(hours), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }
            }
        }

        // Timed / Focus Sessions History (always visible so users can inspect & delete logged sessions)
        item(key = "stats-focus-sessions") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = strideColors.cardSurface,
                border = BorderStroke(1.dp, strideColors.cardBorder),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Focus Sessions (${state.recentFocusSessions.size})",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    if (state.recentFocusSessions.isEmpty()) {
                        Text(
                            text = "No timed sessions yet. Tap the timer icon in the top bar or ▶ on any habit/task to start one.",
                            style = MaterialTheme.typography.bodySmall,
                            color = strideColors.mutedText,
                        )
                    } else {
                        state.recentFocusSessions.take(15).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = row.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${row.modeLabel} · ${row.dateTimeLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = strideColors.mutedText,
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                                ) {
                                    Text(
                                        text = row.durationLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                                androidx.compose.material3.IconButton(
                                    onClick = { viewModel.deleteFocusSession(row.session.id) },
                                ) {
                                    Icon(
                                        imageVector = androidx.compose.material.icons.Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete session",
                                        tint = strideColors.mutedText,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Per-Habit Streaks & Consistency
        if (state.habitRows.isNotEmpty()) {
            item(key = "stats-habits-header") {
                Text("Per-Habit Streaks", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
            }
            items(state.habitRows, key = { "stat-${it.habit.id}" }) { row ->
                val accent = HabitColorPalette.fromKey(row.habit.colorKey)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenHabitDetail(row.habit.id) },
                    shape = RoundedCornerShape(14.dp),
                    color = strideColors.cardSurface,
                    border = BorderStroke(1.dp, strideColors.cardBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HabitIconBadge(
                            iconType = row.habit.iconType,
                            iconValue = row.habit.iconValue,
                            accentColor = accent.primary,
                            size = 34.dp,
                            cornerRadius = 9.dp,
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(row.habit.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "Best ${row.streak.bestStreak}d · ${row.streak.consistencyPercent.roundToInt()}% · ${row.streak.totalCompletions} logs",
                                style = MaterialTheme.typography.labelSmall,
                                color = strideColors.mutedText,
                            )
                        }
                        Text(
                            text = "${row.streak.currentStreak}d",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = accent.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(label: String, value: String, modifier: Modifier = Modifier) {
    val strideColors = StrideThemeTokens.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = strideColors.cardSurface,
        border = BorderStroke(1.dp, strideColors.cardBorder),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = strideColors.mutedText)
            Spacer(Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}
