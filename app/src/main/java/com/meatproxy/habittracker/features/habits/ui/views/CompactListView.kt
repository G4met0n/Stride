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
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.meatproxy.habittracker.core.designsystem.components.SwipeActionRow
import com.meatproxy.habittracker.core.designsystem.components.SwipeEditIcon
import com.meatproxy.habittracker.core.designsystem.palette.HabitColorPalette
import com.meatproxy.habittracker.core.designsystem.theme.StrideThemeTokens
import com.meatproxy.habittracker.core.domain.model.Category
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitType
import com.meatproxy.habittracker.features.habits.ui.HabitCardUiModel
import com.meatproxy.habittracker.features.habits.ui.components.formatNumber

/**
 * Dense, streamlined daily list view with swipe actions and inline numeric steppers.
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
    onStepNumeric: (Habit, Double, Double) -> Unit = { _, _, _ -> },
    onOpenNumericDialog: (HabitCardUiModel) -> Unit,
    onEditHabit: (Habit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val strideColors = StrideThemeTokens.colors
    val spacing = StrideThemeTokens.spacing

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
                verticalArrangement = Arrangement.spacedBy(spacing.listItemGap),
            ) {
                items(habits, key = { it.habit.id }) { model ->
                    val accent = HabitColorPalette.fromKey(model.habit.colorKey)
                    val isCompleted = model.streak.isCompletedToday && !model.isTodayRelapse

                    SwipeActionRow(
                        onSwipeRight = {
                            if (model.habit.type == HabitType.MEASURABLE ||
                                model.habit.type == HabitType.DURATION ||
                                (model.habit.type == HabitType.QUIT && model.habit.dailyCap != null)
                            ) {
                                onOpenNumericDialog(model)
                            } else {
                                if (hapticsEnabled) StrideHaptics.performCheckIn(view)
                                onToggleToday(model.habit)
                            }
                        },
                        onSwipeLeft = { onEditHabit(model.habit) },
                        rightLabel = if (isCompleted) "Undo" else "Done",
                        leftLabel = "Details",
                        leftIcon = SwipeEditIcon,
                        rightColor = accent.primary,
                    ) {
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
                                    .padding(horizontal = spacing.cardPaddingHorizontal, vertical = spacing.cardPaddingVertical),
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
                                    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                                    androidx.compose.foundation.layout.FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = model.habit.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.align(Alignment.CenterVertically),
                                        )
                                        model.tags.take(3).forEach { tag ->
                                            com.meatproxy.habittracker.core.designsystem.components.TagPillBadge(
                                                tag = tag,
                                                modifier = Modifier.align(Alignment.CenterVertically),
                                            )
                                        }
                                        if (model.tags.size > 3) {
                                            com.meatproxy.habittracker.core.designsystem.components.TagOverflowBadge(
                                                remainingCount = model.tags.size - 3,
                                                modifier = Modifier.align(Alignment.CenterVertically),
                                            )
                                        }
                                    }
                                    val stretchHit = com.meatproxy.habittracker.core.domain.engine.ScheduleEngine.isStretchMet(model.habit, model.todayValue)
                                    val subtitle = when {
                                        model.isTodayFreeDay -> "Off-schedule day"
                                        model.habit.type == HabitType.COUNTED || model.habit.type == HabitType.MEASURABLE || model.habit.type == HabitType.DURATION -> {
                                            val base = "${formatNumber(model.todayValue)} / ${formatNumber(model.habit.targetValue)} ${model.habit.unit}".trim()
                                            if (stretchHit) "$base · ★ Stretch" else base
                                        }
                                        model.habit.type == HabitType.QUIT -> {
                                            val cap = model.habit.dailyCap
                                            when {
                                                model.isTodayRelapse -> "Cap exceeded / Relapse"
                                                cap != null -> "${formatNumber(model.todayValue)}/${formatNumber(cap)} ${model.habit.unit} · ${model.streak.currentStreak}d clean".trim()
                                                else -> "${model.streak.currentStreak}d clean"
                                            }
                                        }
                                        else -> if (isCompleted) "Completed" else "Tap to check off"
                                    }
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (model.isTodayRelapse) strideColors.relapseColor else strideColors.mutedText,
                                        maxLines = 1,
                                    )
                                }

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
                                    Spacer(Modifier.width(8.dp))
                                }

                                if (model.habit.type.isNumeric && model.habit.requireExactInput) {
                                    val hasVal = model.todayValue > 0.0 ||
                                        model.isTodayLogged ||
                                        model.habit.targetMode == com.meatproxy.habittracker.core.domain.model.TargetMode.AT_MOST
                                    androidx.compose.material3.OutlinedButton(
                                        onClick = { onOpenNumericDialog(model) },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    ) {
                                        Text(
                                            text = if (hasVal) {
                                                "${formatNumber(model.todayValue)}${model.habit.unit.trim().let { if (it.isEmpty()) "" else " $it" }}"
                                            } else {
                                                "Log"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (model.streak.isCompletedToday) accent.primary else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                } else if (model.habit.type.isNumeric) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                if (hapticsEnabled) StrideHaptics.performTick(view)
                                                onStepNumeric(model.habit, model.todayValue, -1.0)
                                            },
                                            enabled = model.todayValue > 0.0,
                                            modifier = Modifier.size(36.dp),
                                        ) {
                                            Icon(Icons.Rounded.Remove, contentDescription = "Decrement", modifier = Modifier.size(18.dp))
                                        }
                                        Text(
                                            text = formatNumber(model.todayValue),
                                            style = MaterialTheme.typography.labelLarge,
                                            modifier = Modifier
                                                .combinedClickable(onClick = { onOpenNumericDialog(model) })
                                                .padding(horizontal = 4.dp),
                                        )
                                        IconButton(
                                            onClick = {
                                                if (hapticsEnabled) StrideHaptics.performCheckIn(view)
                                                onStepNumeric(model.habit, model.todayValue, 1.0)
                                            },
                                            modifier = Modifier.size(36.dp),
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = "Increment", tint = accent.primary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .combinedClickable(
                                                onClick = {
                                                    if (model.habit.type == HabitType.MEASURABLE ||
                                                        model.habit.type == HabitType.DURATION ||
                                                        (model.habit.type == HabitType.QUIT && model.habit.dailyCap != null)
                                                    ) {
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
                                        val ringTrack = strideColors.emptyTile
                                        val ringFill = if (model.isTodayRelapse) strideColors.relapseColor else accent.primary
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val strokeWidth = 3.5.dp.toPx()
                                            drawCircle(
                                                color = ringTrack,
                                                style = Stroke(width = strokeWidth),
                                            )
                                            if (model.todayRatio > 0f || model.isTodayRelapse) {
                                                drawArc(
                                                    color = ringFill,
                                                    startAngle = -90f,
                                                    sweepAngle = 360f * if (model.isTodayRelapse) 1f else model.todayRatio,
                                                    useCenter = false,
                                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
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
                                                model.isTodayRelapse -> Icon(Icons.Rounded.Close, contentDescription = "Relapse", tint = Color.White, modifier = Modifier.size(16.dp))
                                                model.habit.type == HabitType.QUIT -> Icon(Icons.Rounded.Shield, contentDescription = "Clean", tint = Color.White, modifier = Modifier.size(16.dp))
                                                isCompleted -> Icon(Icons.Rounded.Check, contentDescription = "Completed", tint = Color.White, modifier = Modifier.size(16.dp))
                                                else -> Icon(Icons.Rounded.Add, contentDescription = "Log", tint = accent.primary, modifier = Modifier.size(18.dp))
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
}
