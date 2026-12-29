package com.meatproxy.habittracker.features.habits.ui.views

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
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
import com.meatproxy.habittracker.features.habits.ui.components.formatNumber

/**
 * Dense, streamlined daily list view (HabitKit + TickOff parity) for rapid one-handed check-offs.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CompactListView(
    habits: List<HabitCardUiModel>,
    categories: List<Category>,
    selectedCategoryId: String?,
    hapticsEnabled: Boolean,
    onSelectCategory: (String?) -> Unit,
    onToggleToday: (Habit) -> Unit,
    onOpenNumericDialog: (HabitCardUiModel) -> Unit,
    onEditHabit: (Habit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val strideColors = StrideThemeTokens.colors

    Column(modifier = modifier.fillMaxSize()) {
        CategoryFilterBar(
            categories = categories,
            selectedCategoryId = selectedCategoryId,
            onSelectCategory = onSelectCategory,
        )

        if (habits.isEmpty()) {
            EmptyHabitsPlaceholder(modifier = Modifier.weight(1f))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(habits, key = { it.habit.id }) { model ->
                    val accent = HabitColorPalette.fromKey(model.habit.colorKey)
                    val isCompleted = model.streak.isCompletedToday && !model.isTodayRelapse

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { onEditHabit(model.habit) },
                                onLongClick = { onOpenNumericDialog(model) },
                            ),
                        shape = RoundedCornerShape(16.dp),
                        color = strideColors.cardSurface,
                        border = BorderStroke(1.dp, strideColors.cardBorder),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HabitIconBadge(
                                iconType = model.habit.iconType,
                                iconValue = model.habit.iconValue,
                                accentColor = accent.primary,
                                size = 36.dp,
                                cornerRadius = 10.dp,
                            )

                            Spacer(Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = model.habit.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val subtitle = when {
                                    model.isTodayFreeDay -> "Rest day"
                                    model.habit.type == HabitType.COUNTED || model.habit.type == HabitType.MEASURABLE ->
                                        "${formatNumber(model.todayValue)} / ${formatNumber(model.habit.targetValue)} ${model.habit.unit}".trim()
                                    model.habit.type == HabitType.QUIT ->
                                        if (model.isTodayRelapse) "Relapse logged today" else "Clean today"
                                    else -> if (isCompleted) "Completed" else "Tap to check off"
                                }
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (model.isTodayRelapse) strideColors.relapseColor else strideColors.mutedText,
                                    maxLines = 1,
                                )
                            }

                            // Streak badge
                            if (model.streak.currentStreak > 0) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = accent.primary.copy(alpha = 0.14f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = accent.primary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(Modifier.width(2.dp))
                                        Text(
                                            text = "${model.streak.currentStreak}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent.primary,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                            }

                            // Progress ring + tap-to-check button
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .combinedClickable(
                                        onClick = {
                                            if (model.habit.type == HabitType.MEASURABLE) {
                                                onOpenNumericDialog(model)
                                            } else {
                                                if (hapticsEnabled) StrideHaptics.performCheckIn(view)
                                                onToggleToday(model.habit)
                                            }
                                        },
                                        onLongClick = { onOpenNumericDialog(model) },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                val trackColor = strideColors.emptyTile
                                val ringColor = if (model.isTodayRelapse) strideColors.relapseColor else accent.primary
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                                    drawArc(
                                        color = trackColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = stroke,
                                    )
                                    val sweep = if (model.isTodayRelapse) 360f else model.todayRatio * 360f
                                    if (sweep > 0f) {
                                        drawArc(
                                            color = ringColor,
                                            startAngle = -90f,
                                            sweepAngle = sweep,
                                            useCenter = false,
                                            style = stroke,
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                model.isTodayRelapse -> strideColors.relapseColor
                                                isCompleted -> accent.primary
                                                else -> Color.Transparent
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    when {
                                        model.isTodayRelapse -> Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        isCompleted && model.habit.type == HabitType.QUIT -> Icon(Icons.Rounded.Shield, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        isCompleted -> Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        else -> Icon(Icons.Rounded.Add, null, tint = accent.primary, modifier = Modifier.size(18.dp))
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
