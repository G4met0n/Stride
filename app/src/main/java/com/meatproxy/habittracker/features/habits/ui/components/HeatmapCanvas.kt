package com.meatproxy.habittracker.features.habits.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.meatproxy.habittracker.core.designsystem.palette.HabitAccentColor
import com.meatproxy.habittracker.core.designsystem.theme.StrideThemeTokens
import com.meatproxy.habittracker.core.domain.engine.ColorLegendItem
import com.meatproxy.habittracker.features.habits.domain.HeatmapCell
import com.meatproxy.habittracker.features.habits.domain.MonthCalendarCell

/**
 * High-performance single-pass Compose Canvas rendering a GitHub-style year-long heatmap.
 * 1 tile = 1 day, 1 column = 1 week (7 rows), scrolled so today is aligned at the right edge.
 * Supports multi-phase override colors for Ideal-Range habits (e.g., Sleep tracker).
 */
@Composable
fun YearHeatmapCanvas(
    weeks: List<List<HeatmapCell>>,
    accentColor: HabitAccentColor,
    modifier: Modifier = Modifier,
    tileSize: Dp = 11.dp,
    tileGap: Dp = 3.dp,
) {
    val strideColors = StrideThemeTokens.colors
    val scrollState = rememberScrollState()

    LaunchedEffect(weeks.size) {
        scrollState.scrollTo(scrollState.maxValue)
    }

    val colCount = weeks.size.coerceAtLeast(1)
    val totalWidth = (tileSize + tileGap) * colCount - tileGap
    val totalHeight = (tileSize + tileGap) * 7 - tileGap

    Box(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState),
    ) {
        Canvas(
            modifier = Modifier
                .width(totalWidth)
                .height(totalHeight),
        ) {
            val cellPx = tileSize.toPx()
            val gapPx = tileGap.toPx()
            val stride = cellPx + gapPx
            val corner = CornerRadius(cellPx * 0.26f, cellPx * 0.26f)
            val dotRadius = cellPx * 0.16f

            weeks.forEachIndexed { colIndex, column ->
                val x = colIndex * stride
                column.forEachIndexed { rowIndex, cell ->
                    if (cell.isFuture) return@forEachIndexed
                    val y = rowIndex * stride

                    val fillColor = when {
                        cell.isRelapse -> strideColors.relapseColor.copy(alpha = 0.85f)
                        cell.overrideColorHex != null -> Color(cell.overrideColorHex)
                        cell.ratio > 0f -> accentColor.tileColor(
                            ratio = cell.ratio,
                            emptyTile = strideColors.emptyTile,
                            isDark = strideColors.isDark,
                        )
                        else -> strideColors.emptyTile
                    }

                    drawRoundRect(
                        color = fillColor,
                        topLeft = Offset(x, y),
                        size = Size(cellPx, cellPx),
                        cornerRadius = corner,
                    )

                    if (cell.isFreeDay && cell.ratio <= 0f && !cell.isRelapse) {
                        drawCircle(
                            color = strideColors.freeDayDot,
                            radius = dotRadius,
                            center = Offset(x + cellPx / 2f, y + cellPx / 2f),
                        )
                    }

                    if (cell.isToday) {
                        drawRoundRect(
                            color = if (strideColors.isDark) Color.White.copy(alpha = 0.75f) else Color.Black.copy(alpha = 0.55f),
                            topLeft = Offset(x + 0.75f, y + 0.75f),
                            size = Size(cellPx - 1.5f, cellPx - 1.5f),
                            cornerRadius = corner,
                            style = Stroke(width = 1.5f),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Sleek dot legend strip displayed beneath Ideal-Range habit heatmaps (e.g. ● <6h ● 6h ● 7h ● 8h ● 9h+).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorPhaseLegendRow(
    items: List<ColorLegendItem>,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val mutedText = StrideThemeTokens.colors.mutedText
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items.forEach { item ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(item.colorHex)),
                )
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = mutedText,
                )
            }
        }
    }
}

/**
 * Compact 7-column monthly calendar Canvas used inside the 3-column Month Comparison View.
 */
@Composable
fun MiniMonthCalendarCanvas(
    cells: List<MonthCalendarCell>,
    accentColor: HabitAccentColor,
    modifier: Modifier = Modifier,
) {
    val strideColors = StrideThemeTokens.colors
    val rows = ((cells.size + 6) / 7).coerceAtLeast(5)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height((rows * 14).dp),
    ) {
        val cols = 7
        val gap = 3.dp.toPx()
        val cellW = (size.width - gap * (cols - 1)) / cols
        val cellH = (size.height - gap * (rows - 1)) / rows
        val cellSize = minOf(cellW, cellH).coerceAtLeast(4f)
        val totalGridW = cellSize * cols + gap * (cols - 1)
        val offsetX = (size.width - totalGridW) / 2f
        val corner = CornerRadius(cellSize * 0.28f, cellSize * 0.28f)

        cells.forEachIndexed { index, cell ->
            if (cell.dayOfMonth == null) return@forEachIndexed
            val col = index % cols
            val row = index / cols
            val x = offsetX + col * (cellSize + gap)
            val y = row * (cellSize + gap)

            val fillColor = when {
                cell.isFuture -> strideColors.emptyTile.copy(alpha = 0.35f)
                cell.isRelapse -> strideColors.relapseColor.copy(alpha = 0.85f)
                cell.overrideColorHex != null -> Color(cell.overrideColorHex)
                cell.ratio > 0f -> accentColor.tileColor(
                    ratio = cell.ratio,
                    emptyTile = strideColors.emptyTile,
                    isDark = strideColors.isDark,
                )
                else -> strideColors.emptyTile
            }

            drawRoundRect(
                color = fillColor,
                topLeft = Offset(x, y),
                size = Size(cellSize, cellSize),
                cornerRadius = corner,
            )

            if (cell.isFreeDay && cell.ratio <= 0f && !cell.isRelapse && !cell.isFuture) {
                drawCircle(
                    color = strideColors.freeDayDot,
                    radius = cellSize * 0.16f,
                    center = Offset(x + cellSize / 2f, y + cellSize / 2f),
                )
            }
        }
    }
}
