package com.meatproxy.habittracker.features.habits.ui.views

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.meatproxy.habittracker.core.designsystem.components.HabitIconBadge
import com.meatproxy.habittracker.core.designsystem.palette.HabitColorPalette
import com.meatproxy.habittracker.core.designsystem.theme.StrideThemeTokens
import com.meatproxy.habittracker.core.domain.model.Category
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.features.habits.ui.HabitCardUiModel
import com.meatproxy.habittracker.features.habits.ui.components.MiniMonthCalendarCanvas
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * 3-column swipeable Month Comparison View (HabitKit parity) comparing monthly patterns side-by-side.
 */
@Composable
fun MonthComparisonView(
    habits: List<HabitCardUiModel>,
    categories: List<Category>,
    selectedCategoryId: String?,
    selectedMonth: YearMonth,
    canGoNextMonth: Boolean,
    onSelectCategory: (String?) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onEditHabit: (Habit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strideColors = StrideThemeTokens.colors
    val monthFormatter = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }
    var dragAccum by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(selectedMonth, canGoNextMonth) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onHorizontalDrag = { _, dragAmount -> dragAccum += dragAmount },
                    onDragEnd = {
                        if (dragAccum > 80f) onPreviousMonth()
                        else if (dragAccum < -80f && canGoNextMonth) onNextMonth()
                    },
                )
            },
    ) {
        CategoryFilterBar(
            categories = categories,
            selectedCategoryId = selectedCategoryId,
            onSelectCategory = onSelectCategory,
        )

        // Month selector header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onPreviousMonth) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month")
            }
            Text(
                text = selectedMonth.format(monthFormatter),
                style = MaterialTheme.typography.titleMedium,
            )
            IconButton(onClick = onNextMonth, enabled = canGoNextMonth) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month")
            }
        }

        if (habits.isEmpty()) {
            EmptyHabitsPlaceholder(modifier = Modifier.weight(1f))
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 96.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(habits, key = { it.habit.id }) { model ->
                    val accent = HabitColorPalette.fromKey(model.habit.colorKey)
                    val completedInMonth = model.monthCells.count { it.ratio >= 1f && !it.isFuture }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEditHabit(model.habit) },
                        shape = RoundedCornerShape(16.dp),
                        color = strideColors.cardSurface,
                        border = BorderStroke(1.dp, strideColors.cardBorder),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                HabitIconBadge(
                                    iconType = model.habit.iconType,
                                    iconValue = model.habit.iconValue,
                                    accentColor = accent.primary,
                                    size = 24.dp,
                                    cornerRadius = 7.dp,
                                )
                                Text(
                                    text = model.habit.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            Spacer(Modifier.height(8.dp))

                            MiniMonthCalendarCanvas(
                                cells = model.monthCells,
                                accentColor = accent,
                            )

                            Spacer(Modifier.height(6.dp))

                            Text(
                                text = "$completedInMonth days",
                                style = MaterialTheme.typography.labelSmall,
                                color = strideColors.mutedText,
                            )
                        }
                    }
                }
            }
        }
    }
}
