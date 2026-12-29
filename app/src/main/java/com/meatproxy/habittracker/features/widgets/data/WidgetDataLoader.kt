package com.meatproxy.habittracker.features.widgets.data

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.ui.graphics.toArgb
import com.meatproxy.habittracker.core.database.StrideDatabase
import com.meatproxy.habittracker.core.database.toDomain
import com.meatproxy.habittracker.core.datastore.UserPreferencesRepository
import com.meatproxy.habittracker.core.designsystem.palette.HabitColorPalette
import com.meatproxy.habittracker.core.designsystem.theme.ThemeMode
import com.meatproxy.habittracker.core.domain.engine.ScheduleEngine
import com.meatproxy.habittracker.core.domain.engine.StreakEngine
import com.meatproxy.habittracker.core.domain.model.CompletionStatus
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.StreakSummary
import com.meatproxy.habittracker.core.domain.time.DateProvider
import com.meatproxy.habittracker.features.habits.data.HabitRepository
import com.meatproxy.habittracker.features.habits.domain.HabitGridLayout
import com.meatproxy.habittracker.features.habits.domain.HeatmapCell
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun database(): StrideDatabase
    fun habitRepository(): HabitRepository
    fun userPreferencesRepository(): UserPreferencesRepository
    fun dateProvider(): DateProvider
}

data class WidgetThemeColors(
    val background: Int,
    val surface: Int,
    val textPrimary: Int,
    val textMuted: Int,
    val emptyTile: Int,
    val freeDayDot: Int,
    val isDark: Boolean,
)

data class WidgetHabitSnapshot(
    val habit: Habit,
    val streak: StreakSummary,
    val todayValue: Double,
    val isCompletedToday: Boolean,
    val isTodayRelapse: Boolean,
    val heatmapWeeks: List<List<HeatmapCell>>,
)

object WidgetDataLoader {

    fun entryPoint(context: Context): WidgetEntryPoint =
        EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)

    fun resolveThemeColors(context: Context, mode: ThemeMode): WidgetThemeColors {
        val systemNight = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val isOled = mode == ThemeMode.OLED_BLACK
        val isDark = when (mode) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK, ThemeMode.OLED_BLACK -> true
            ThemeMode.SYSTEM -> systemNight
        }
        return when {
            isOled -> WidgetThemeColors(
                background = Color.BLACK,
                surface = Color.parseColor("#0D0D10"),
                textPrimary = Color.WHITE,
                textMuted = Color.parseColor("#8E95A3"),
                emptyTile = Color.parseColor("#1A1A20"),
                freeDayDot = Color.parseColor("#5A6070"),
                isDark = true,
            )
            isDark -> WidgetThemeColors(
                background = Color.parseColor("#17181C"),
                surface = Color.parseColor("#20222A"),
                textPrimary = Color.parseColor("#F3F4F6"),
                textMuted = Color.parseColor("#9CA3AF"),
                emptyTile = Color.parseColor("#2A2D36"),
                freeDayDot = Color.parseColor("#6B7280"),
                isDark = true,
            )
            else -> WidgetThemeColors(
                background = Color.WHITE,
                surface = Color.parseColor("#F3F4F6"),
                textPrimary = Color.parseColor("#0F172A"),
                textMuted = Color.parseColor("#64748B"),
                emptyTile = Color.parseColor("#EBEDF0"),
                freeDayDot = Color.parseColor("#9AA3B2"),
                isDark = false,
            )
        }
    }

    /**
     * Reactive Room Flow for a single-habit widget so active Glance sessions recompose immediately
     * on ANY database or preference change (even without waiting for session expiry).
     */
    fun observeSingleHabit(
        context: Context,
        preferredHabitId: String?,
        weekCount: Int,
    ): Flow<WidgetHabitSnapshot?> {
        val ep = entryPoint(context)
        val db = ep.database()
        val today = ep.dateProvider().today()
        val rangeStart = today.minusWeeks(weekCount.toLong() + 2).toEpochDay()
        val rangeEnd = today.plusDays(1).toEpochDay()

        return combine(
            db.habitDao().observeActiveHabits(),
            db.habitCompletionDao().observeCompletionsInRange(rangeStart, rangeEnd),
            ep.userPreferencesRepository().preferences,
        ) { activeEntities, completionEntities, prefs ->
            val currentToday = ep.dateProvider().today()
            val todayEpoch = currentToday.toEpochDay()
            val active = activeEntities.map { it.toDomain() }
            val habit = active.firstOrNull { it.id == preferredHabitId } ?: active.firstOrNull()
                ?: return@combine null
            val completions = completionEntities
                .filter { it.habitId == habit.id }
                .map { it.toDomain() }
            val byDay = completions.associateBy { it.epochDay }
            val todayComp = byDay[todayEpoch]

            WidgetHabitSnapshot(
                habit = habit,
                streak = StreakEngine.calculate(habit, completions, currentToday, prefs.firstDayOfWeek),
                todayValue = todayComp?.value ?: 0.0,
                isCompletedToday = ScheduleEngine.isDayFulfilled(habit, currentToday, todayComp),
                isTodayRelapse = todayComp?.status == CompletionStatus.RELAPSE,
                heatmapWeeks = HabitGridLayout.buildHeatmapWeeks(
                    habit = habit,
                    completionsByDay = byDay,
                    today = currentToday,
                    firstDayOfWeek = prefs.firstDayOfWeek,
                    weekCount = weekCount,
                ),
            )
        }
    }

    /**
     * Reactive Room Flow for the Multi-Habit widget.
     */
    fun observeTodayHabits(context: Context): Flow<List<WidgetHabitSnapshot>> {
        val ep = entryPoint(context)
        val db = ep.database()
        val today = ep.dateProvider().today()
        val rangeStart = today.minusDays(65).toEpochDay()
        val rangeEnd = today.plusDays(1).toEpochDay()

        return combine(
            db.habitDao().observeActiveHabits(),
            db.habitCompletionDao().observeCompletionsInRange(rangeStart, rangeEnd),
            ep.userPreferencesRepository().preferences,
        ) { activeEntities, completionEntities, prefs ->
            val currentToday = ep.dateProvider().today()
            val todayEpoch = currentToday.toEpochDay()
            val active = activeEntities.map { it.toDomain() }
            val completionsByHabit = completionEntities
                .map { it.toDomain() }
                .groupBy { it.habitId }

            active.map { habit ->
                val logs = completionsByHabit[habit.id].orEmpty()
                val byDay = logs.associateBy { it.epochDay }
                val todayComp = byDay[todayEpoch]
                WidgetHabitSnapshot(
                    habit = habit,
                    streak = StreakEngine.calculate(habit, logs, currentToday, prefs.firstDayOfWeek),
                    todayValue = todayComp?.value ?: 0.0,
                    isCompletedToday = ScheduleEngine.isDayFulfilled(habit, currentToday, todayComp),
                    isTodayRelapse = todayComp?.status == CompletionStatus.RELAPSE,
                    heatmapWeeks = emptyList(),
                )
            }
        }
    }

    suspend fun loadSingleHabit(
        context: Context,
        preferredHabitId: String?,
        weekCount: Int,
    ): WidgetHabitSnapshot? = observeSingleHabit(context, preferredHabitId, weekCount).first()

    suspend fun loadTodayHabits(context: Context): List<WidgetHabitSnapshot> =
        observeTodayHabits(context).first()

    /**
     * Renders a crisp heatmap Bitmap for Glance ImageProvider (respecting Ideal-Range color phases & rest dots).
     */
    fun renderHeatmapBitmap(
        habit: Habit,
        weeks: List<List<HeatmapCell>>,
        themeColors: WidgetThemeColors,
        widthPx: Int,
        heightPx: Int,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx.coerceAtLeast(1), heightPx.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cols = weeks.size.coerceAtLeast(1)
        val rows = 7
        val gap = (widthPx * 0.012f).coerceIn(3f, 8f)
        val cellW = (widthPx - gap * (cols - 1)) / cols
        val cellH = (heightPx - gap * (rows - 1)) / rows
        val cellSize = minOf(cellW, cellH).coerceAtLeast(4f)
        val totalW = cellSize * cols + gap * (cols - 1)
        val totalH = cellSize * rows + gap * (rows - 1)
        val startX = (widthPx - totalW) / 2f
        val startY = (heightPx - totalH) / 2f
        val radius = cellSize * 0.28f

        val accent = HabitColorPalette.fromKey(habit.colorKey)
        val composeEmpty = androidx.compose.ui.graphics.Color(themeColors.emptyTile)
        val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = themeColors.freeDayDot }

        weeks.forEachIndexed { colIdx, column ->
            val x = startX + colIdx * (cellSize + gap)
            column.forEachIndexed { rowIdx, cell ->
                if (cell.isFuture) return@forEachIndexed
                val y = startY + rowIdx * (cellSize + gap)
                tilePaint.color = when {
                    cell.isRelapse -> Color.parseColor("#EF4444")
                    cell.overrideColorHex != null -> cell.overrideColorHex.toInt()
                    cell.ratio > 0f -> accent.tileColor(cell.ratio, composeEmpty, themeColors.isDark).toArgb()
                    else -> themeColors.emptyTile
                }
                canvas.drawRoundRect(RectF(x, y, x + cellSize, y + cellSize), radius, radius, tilePaint)
                if (cell.isFreeDay && cell.ratio <= 0f && !cell.isRelapse) {
                    canvas.drawCircle(x + cellSize / 2f, y + cellSize / 2f, cellSize * 0.16f, dotPaint)
                }
            }
        }
        return bmp
    }
}
