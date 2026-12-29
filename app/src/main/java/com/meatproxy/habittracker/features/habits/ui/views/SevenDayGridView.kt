package com.meatproxy.habittracker.features.habits.ui.views

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.meatproxy.habittracker.core.designsystem.components.HabitIconBadge
import com.meatproxy.habittracker.core.designsystem.components.StrideHaptics
import com.meatproxy.habittracker.core.designsystem.palette.HabitColorPalette
import com.meatproxy.habittracker.core.designsystem.theme.StrideThemeTokens
import com.meatproxy.habittracker.core.domain.model.Category
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitType
import com.meatproxy.habittracker.features.habits.ui.HabitCardUiModel
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * 7-day habit grid for ultra-fast recent logging & backdating.
 * Tapping any day cell toggles or opens numeric logging for that exact logical day.
 */
@Composable
fun SevenDayGridView(
    habits: List<HabitCardUiModel>,
    categories: List<Category>,
    selectedCategoryId: String?,
    today: LocalDate,
    hapticsEnabled: Boolean,
    onSelectCategory: (String?) -> Unit,
    onToggleDay: (Habit, Long) -> Unit,
    onOpenNumericForDay: (HabitCardUiModel, Long) -> Unit,
    onEditHabit: (Habit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val strideColors = StrideThemeTokens.colors
    val spacing = StrideThemeTokens.spacing
    val days = (6 downTo 0).map { today.minusDays(it.toLong()) }

    Column(modifier = modifier.fillMaxSize()) {
        CategoryFilterBar(
            categories = categories,
            selectedCategoryId = selectedCategoryId,
            onSelectCategory = onSelectCategory,
        )

        if (habits.isEmpty()) {
            EmptyHabitsPlaceholder(modifier = Modifier.weight(1f))
        } else {
            // Day column headers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.weight(1f))
                days.forEach { d ->
                    val isToday = d == today
                    Column(
                        modifier = Modifier.width(34.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isToday) MaterialTheme.colorScheme.primary else strideColors.mutedText,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                        )
                        Text(
                            text = "${d.dayOfMonth}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isToday) MaterialTheme.colorScheme.primary else strideColors.mutedText,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(spacing.listItemGap),
            ) {
                items(habits, key = { it.habit.id }) { model ->
                    val accent = HabitColorPalette.fromKey(model.habit.colorKey)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEditHabit(model.habit) },
                        shape = RoundedCornerShape(14.dp),
                        color = strideColors.cardSurface,
                        border = BorderStroke(1.dp, strideColors.cardBorder),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = spacing.cardPaddingHorizontal,
                                    vertical = spacing.cardPaddingVertical,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HabitIconBadge(
                                iconType = model.habit.iconType,
                                iconValue = model.habit.iconValue,
                                accentColor = accent.primary,
                                size = 30.dp,
                                cornerRadius = 8.dp,
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = model.habit.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (model.streak.currentStreak > 0) {
                                    Text(
                                        text = "${model.streak.currentStreak}d streak",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent.primary,
                                    )
                                }
                                if (model.tags.isNotEmpty()) {
                                    Spacer(Modifier.height(2.dp))
                                    com.meatproxy.habittracker.core.designsystem.components.TagPillRow(
                                        tags = model.tags,
                                        maxVisible = 2,
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                model.last7Days.forEach { cell ->
                                    val bg = when {
                                        cell.isRelapse -> strideColors.relapseColor
                                        cell.overrideColorHex != null -> Color(cell.overrideColorHex)
                                        cell.ratio > 0f -> accent.tileColor(cell.ratio, strideColors.emptyTile, strideColors.isDark)
                                        else -> strideColors.emptyTile
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(bg)
                                            .then(
                                                if (cell.isToday) {
                                                    Modifier.border(1.2.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                                } else {
                                                    Modifier
                                                },
                                            )
                                            .clickable {
                                                if (hapticsEnabled) StrideHaptics.performTick(view)
                                                if (model.habit.type == HabitType.MEASURABLE ||
                                                    model.habit.type == HabitType.COUNTED ||
                                                    model.habit.type == HabitType.DURATION ||
                                                    (model.habit.type == HabitType.QUIT && model.habit.dailyCap != null)
                                                ) {
                                                    onOpenNumericForDay(model, cell.epochDay)
                                                } else {
                                                    onToggleDay(model.habit, cell.epochDay)
                                                }
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        val iconTint = if (bg.luminance() > 0.36f) Color(0xFF09090B) else Color.White
                                        when {
                                            cell.isRelapse -> Icon(Icons.Rounded.Close, contentDescription = "Relapse", tint = Color.White, modifier = Modifier.size(14.dp))
                                            cell.ratio >= 0.99f -> Icon(Icons.Rounded.Check, contentDescription = "Done", tint = iconTint, modifier = Modifier.size(14.dp))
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
