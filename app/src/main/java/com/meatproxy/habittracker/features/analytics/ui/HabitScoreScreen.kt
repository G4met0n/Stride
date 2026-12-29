package com.meatproxy.habittracker.features.analytics.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meatproxy.habittracker.core.designsystem.components.HabitIconBadge
import com.meatproxy.habittracker.core.designsystem.palette.HabitColorPalette
import com.meatproxy.habittracker.core.designsystem.theme.StrideThemeTokens
import com.meatproxy.habittracker.core.domain.engine.HabitScoreEngine
import com.meatproxy.habittracker.core.domain.model.DailyScorePoint
import com.meatproxy.habittracker.features.analytics.share.ShareCardRenderer
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitScoreScreen(
    onBack: () -> Unit,
    onOpenHabitDetail: (String) -> Unit,
    viewModel: HabitScoreViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strideColors = StrideThemeTokens.colors
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val emerald = Color(0xFF10B981)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                title = { Text("Habit Score & Insights", style = MaterialTheme.typography.titleLarge) },
                actions = {
                    IconButton(
                        onClick = {
                            val file = ShareCardRenderer.renderHabitScoreCard(
                                context = context,
                                overall = state.overall,
                                trend = state.trend30Days,
                                themeMode = state.preferences.themeMode,
                                systemDark = systemDark,
                            )
                            ShareCardRenderer.sharePng(context, file, "Share Habit Score")
                        },
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share Habit Score")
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
            // 1. Score Gauge & Progression Level Hero Card
            item(key = "hero") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = strideColors.cardSurface,
                    border = BorderStroke(1.dp, strideColors.cardBorder),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier.size(180.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            val trackColor = strideColors.emptyTile
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                                drawArc(
                                    color = trackColor,
                                    startAngle = 135f,
                                    sweepAngle = 270f,
                                    useCenter = false,
                                    style = stroke,
                                )
                                val sweep = (state.overall.score / 100.0).toFloat().coerceIn(0f, 1f) * 270f
                                if (sweep > 0f) {
                                    drawArc(
                                        color = emerald,
                                        startAngle = 135f,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        style = stroke,
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${state.overall.score.roundToInt()}",
                                    style = MaterialTheme.typography.headlineLarge,
                                )
                                Text(
                                    text = "out of 100",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = strideColors.mutedText,
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Level ${state.overall.level.level} · ${state.overall.level.title}",
                            style = MaterialTheme.typography.titleLarge,
                            color = emerald,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "New habits ramp in smoothly over ${HabitScoreEngine.RAMP_UP_DAYS.toInt()} days so adding habits never drops your score.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = strideColors.mutedText,
                        )
                    }
                }
            }

            // 2. 30-Day Historical Score Trend Graph
            item(key = "trend") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = strideColors.cardSurface,
                    border = BorderStroke(1.dp, strideColors.cardBorder),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("30-Day Score Trend", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(12.dp))
                        ScoreTrendChart(
                            points = state.trend30Days,
                            lineColor = emerald,
                            gridColor = strideColors.cardBorder,
                        )
                    }
                }
            }

            // 3. Share Cards & Year-in-Review ("Wrapped")
            item(key = "wrapped") {
                val wrapped = state.yearWrapped
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = strideColors.cardSurface,
                    border = BorderStroke(1.dp, strideColors.cardBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = emerald, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${wrapped?.year ?: ""} Year in Review (Wrapped)",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        if (wrapped != null) {
                            Text(
                                text = "${wrapped.totalCheckIns} check-ins across ${wrapped.activeDaysCount} active days · Best streak: ${wrapped.longestStreak}d",
                                style = MaterialTheme.typography.bodyMedium,
                                color = strideColors.mutedText,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = {
                                        val file = ShareCardRenderer.renderYearWrappedCard(
                                            context = context,
                                            summary = wrapped,
                                            themeMode = state.preferences.themeMode,
                                            systemDark = systemDark,
                                        )
                                        ShareCardRenderer.sharePng(context, file, "Share ${wrapped.year} Wrapped")
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text("Share Wrapped PNG")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val file = ShareCardRenderer.renderHabitScoreCard(
                                            context = context,
                                            overall = state.overall,
                                            trend = state.trend30Days,
                                            themeMode = state.preferences.themeMode,
                                            systemDark = systemDark,
                                        )
                                        ShareCardRenderer.sharePng(context, file, "Share Habit Score")
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text("Share Score")
                                }
                            }
                        }
                    }
                }
            }

            // 4. Per-Habit Breakdown
            item(key = "breakdown_header") {
                Text("Per-Habit Consistency", style = MaterialTheme.typography.titleMedium)
            }

            items(state.habitRows, key = { it.habit.id }) { row ->
                val accent = HabitColorPalette.fromKey(row.habit.colorKey)
                val rampPct = (row.summary.maturityWeight * 100).roundToInt()

                Surface(
                    onClick = { onOpenHabitDetail(row.habit.id) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = strideColors.cardSurface,
                    border = BorderStroke(1.dp, strideColors.cardBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HabitIconBadge(
                            iconType = row.habit.iconType,
                            iconValue = row.habit.iconValue,
                            accentColor = accent.primary,
                            size = 36.dp,
                            cornerRadius = 10.dp,
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(row.habit.name, style = MaterialTheme.typography.titleMedium)
                            val weightNote = if (rampPct < 100) {
                                "Ramping in (${row.summary.scheduledDaysEvaluated}/${HabitScoreEngine.RAMP_UP_DAYS.toInt()}d)"
                            } else {
                                "Full weight · ${row.summary.scheduledDaysEvaluated} days"
                            }
                            Text(weightNote, style = MaterialTheme.typography.labelSmall, color = strideColors.mutedText)
                        }
                        Text(
                            text = "${row.summary.score.roundToInt()}",
                            style = MaterialTheme.typography.titleLarge,
                            color = accent.primary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreTrendChart(
    points: List<DailyScorePoint>,
    lineColor: Color,
    gridColor: Color,
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp),
    ) {
        // Horizontal reference lines at 25%, 50%, 75%, 100%
        listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
            val y = size.height * frac
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
            )
        }

        if (points.size < 2) return@Canvas
        val stepX = size.width / (points.size - 1)
        val linePath = Path()
        val fillPath = Path()

        points.forEachIndexed { idx, pt ->
            val x = idx * stepX
            val y = size.height - ((pt.score / 100.0).toFloat().coerceIn(0f, 1f) * size.height)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent),
            ),
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}
