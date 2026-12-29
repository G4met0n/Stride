package com.meatproxy.habittracker.features.habits.ui.views

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.meatproxy.habittracker.core.designsystem.components.HabitIconBadge
import com.meatproxy.habittracker.core.designsystem.components.StrideHaptics
import com.meatproxy.habittracker.core.designsystem.palette.HabitColorPalette
import com.meatproxy.habittracker.core.designsystem.theme.StrideThemeTokens
import com.meatproxy.habittracker.core.domain.model.Category
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitType
import com.meatproxy.habittracker.features.habits.ui.HabitCardUiModel
import com.meatproxy.habittracker.features.habits.ui.components.YearHeatmapCanvas
import com.meatproxy.habittracker.features.habits.ui.components.formatNumber

@Composable
fun CategoryFilterBar(
    categories: List<Category>,
    selectedCategoryId: String?,
    onSelectCategory: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (categories.isEmpty()) return
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "all") {
            FilterChip(
                selected = selectedCategoryId == null,
                onClick = { onSelectCategory(null) },
                label = { Text("All") },
            )
        }
        items(categories, key = { it.id }) { cat ->
            FilterChip(
                selected = selectedCategoryId == cat.id,
                onClick = {
                    onSelectCategory(if (selectedCategoryId == cat.id) null else cat.id)
                },
                label = { Text(cat.name) },
            )
        }
    }
}

@Composable
fun ClassicHeatmapView(
    habits: List<HabitCardUiModel>,
    categories: List<Category>,
    selectedCategoryId: String?,
    showYesterdayToggle: Boolean,
    hapticsEnabled: Boolean,
    onSelectCategory: (String?) -> Unit,
    onToggleToday: (Habit) -> Unit,
    onToggleYesterday: (Habit) -> Unit,
    onOpenNumericDialog: (HabitCardUiModel) -> Unit,
    onEditHabit: (Habit) -> Unit,
    onReorderHabits: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    var localOrder by remember(habits) { mutableStateOf(habits) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    Column(modifier = modifier.fillMaxSize()) {
        CategoryFilterBar(
            categories = categories,
            selectedCategoryId = selectedCategoryId,
            onSelectCategory = onSelectCategory,
        )

        if (localOrder.isEmpty()) {
            EmptyHabitsPlaceholder(modifier = Modifier.weight(1f))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                itemsIndexed(localOrder, key = { _, item -> item.habit.id }) { index, item ->
                    val isDragging = draggingId == item.habit.id
                    ClassicHabitCard(
                        model = item,
                        showYesterdayToggle = showYesterdayToggle,
                        hapticsEnabled = hapticsEnabled,
                        isDragging = isDragging,
                        onToggleToday = {
                            if (item.habit.requireExactInput ||
                                item.habit.type == HabitType.MEASURABLE ||
                                item.habit.type == HabitType.DURATION ||
                                (item.habit.type == HabitType.QUIT && item.habit.dailyCap != null)
                            ) {
                                onOpenNumericDialog(item)
                            } else {
                                if (hapticsEnabled) StrideHaptics.performCheckIn(view)
                                onToggleToday(item.habit)
                            }
                        },
                        onLongPressCheckIn = { onOpenNumericDialog(item) },
                        onToggleYesterday = {
                            if (hapticsEnabled) StrideHaptics.performTick(view)
                            onToggleYesterday(item.habit)
                        },
                        onClickCard = { onEditHabit(item.habit) },
                        modifier = Modifier
                            .zIndex(if (isDragging) 1f else 0f)
                            .graphicsLayer {
                                if (isDragging) {
                                    translationY = dragOffsetY
                                    scaleX = 1.02f
                                    scaleY = 1.02f
                                    shadowElevation = 16f
                                }
                            }
                            .pointerInput(localOrder.size) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        draggingId = item.habit.id
                                        dragOffsetY = 0f
                                        if (hapticsEnabled) StrideHaptics.performDragStart(view)
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetY += dragAmount.y
                                        val currentIdx = localOrder.indexOfFirst { it.habit.id == draggingId }
                                        val thresholdPx = 180f
                                        if (currentIdx != -1) {
                                            if (dragOffsetY > thresholdPx && currentIdx < localOrder.lastIndex) {
                                                val mutable = localOrder.toMutableList()
                                                val moved = mutable.removeAt(currentIdx)
                                                mutable.add(currentIdx + 1, moved)
                                                localOrder = mutable
                                                dragOffsetY -= thresholdPx
                                                if (hapticsEnabled) StrideHaptics.performTick(view)
                                            } else if (dragOffsetY < -thresholdPx && currentIdx > 0) {
                                                val mutable = localOrder.toMutableList()
                                                val moved = mutable.removeAt(currentIdx)
                                                mutable.add(currentIdx - 1, moved)
                                                localOrder = mutable
                                                dragOffsetY += thresholdPx
                                                if (hapticsEnabled) StrideHaptics.performTick(view)
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        draggingId = null
                                        dragOffsetY = 0f
                                        onReorderHabits(localOrder.map { it.habit.id })
                                    },
                                    onDragCancel = {
                                        draggingId = null
                                        dragOffsetY = 0f
                                    },
                                )
                            },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ClassicHabitCard(
    model: HabitCardUiModel,
    showYesterdayToggle: Boolean,
    hapticsEnabled: Boolean,
    isDragging: Boolean,
    onToggleToday: () -> Unit,
    onLongPressCheckIn: () -> Unit,
    onToggleYesterday: () -> Unit,
    onClickCard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strideColors = StrideThemeTokens.colors
    val accent = HabitColorPalette.fromKey(model.habit.colorKey)
    val isCompleted = model.streak.isCompletedToday && !model.isTodayRelapse

    val checkBg by animateColorAsState(
        targetValue = when {
            model.isTodayRelapse -> strideColors.relapseColor
            isCompleted -> accent.primary
            else -> accent.primary.copy(alpha = 0.14f)
        },
        label = "checkBg",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClickCard),
        shape = RoundedCornerShape(20.dp),
        color = strideColors.cardSurface,
        border = BorderStroke(
            width = if (isDragging) 1.5.dp else 1.dp,
            color = if (isDragging) accent.primary else strideColors.cardBorder,
        ),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HabitIconBadge(
                    iconType = model.habit.iconType,
                    iconValue = model.habit.iconValue,
                    accentColor = accent.primary,
                    size = 40.dp,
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (model.habit.description.isNotBlank()) {
                            Text(
                                text = model.habit.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = strideColors.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                        }
                        if (model.streak.currentStreak > 0) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = accent.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "${model.streak.currentStreak}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                if (showYesterdayToggle && model.habit.type != HabitType.QUIT) {
                    Box(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (model.isYesterdayCompleted) accent.primary.copy(alpha = 0.2f)
                                else strideColors.emptyTile,
                            )
                            .clickable(onClick = onToggleYesterday),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = "Toggle yesterday",
                            tint = if (model.isYesterdayCompleted) accent.primary else strideColors.mutedText,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                // Primary check-off button (supports tap + long-press for numeric/rest day)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(checkBg)
                        .combinedClickable(
                            onClick = onToggleToday,
                            onLongClick = onLongPressCheckIn,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    when (model.habit.type) {
                        HabitType.BOOLEAN -> Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Complete",
                            tint = if (isCompleted) Color.White else accent.primary,
                            modifier = Modifier.size(22.dp),
                        )

                        HabitType.COUNTED -> {
                            if (isCompleted) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Completed",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            } else if (model.todayValue > 0.0) {
                                Text(
                                    text = "${model.todayValue.toInt()}/${model.habit.targetValue.toInt()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Increment",
                                    tint = accent.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }

                        HabitType.MEASURABLE,
                        HabitType.DURATION,
                        -> {
                            val isAtMost = model.habit.targetMode == com.meatproxy.habittracker.core.domain.model.TargetMode.AT_MOST
                            if (model.todayValue > 0.0 || model.isTodayLogged || isAtMost) {
                                Text(
                                    text = formatNumber(model.todayValue),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isCompleted) Color.White else accent.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Log value",
                                    tint = accent.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }

                        HabitType.QUIT -> Icon(
                            imageVector = if (model.isTodayRelapse) Icons.Rounded.Close else Icons.Rounded.Shield,
                            contentDescription = if (model.isTodayRelapse) "Relapsed" else "Clean",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            YearHeatmapCanvas(
                weeks = model.heatmapWeeks,
                accentColor = accent,
            )

            if (com.meatproxy.habittracker.core.domain.engine.ColorPhaseEngine.shouldShowLegend(
                    habit = model.habit,
                    context = model.colorPhaseContext,
                )
            ) {
                Spacer(Modifier.height(8.dp))
                com.meatproxy.habittracker.features.habits.ui.components.ColorPhaseLegendRow(
                    items = com.meatproxy.habittracker.core.domain.engine.ColorPhaseEngine.buildLegend(
                        habit = model.habit,
                        context = model.colorPhaseContext,
                    ),
                )
            }
        }
    }
}

@Composable
fun EmptyHabitsPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp),
        ) {
            Text(
                text = "No habits yet",
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Tap + to create your first habit and start building your heatmap.",
                style = MaterialTheme.typography.bodyMedium,
                color = StrideThemeTokens.colors.mutedText,
            )
        }
    }
}
