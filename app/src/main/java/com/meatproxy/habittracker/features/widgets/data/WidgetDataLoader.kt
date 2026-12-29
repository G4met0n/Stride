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
    fun taskRepository(): com.meatproxy.habittracker.features.tasks.data.TaskRepository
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
    val accent: Int = Color.parseColor("#10B981"),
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

    fun observeAppThemeMode(context: Context): Flow<ThemeMode> =
        kotlinx.coroutines.flow.flow {
            entryPoint(context).userPreferencesRepository().preferences.collect { emit(it.themeMode) }
        }

    /**
     * Resolves the effective widget colors: when [widgetOverride] is [ThemeMode.SYSTEM] (default),
     * the widget automatically follows the user's selected [appTheme] from Settings.
     */
    fun resolveEffectiveThemeColors(
        context: Context,
        widgetOverride: ThemeMode,
        appTheme: ThemeMode,
    ): WidgetThemeColors {
        val chosen = if (widgetOverride == ThemeMode.SYSTEM) appTheme else widgetOverride
        return resolveThemeColors(context, chosen)
    }

    fun resolveThemeColors(context: Context, mode: ThemeMode): WidgetThemeColors {
        val systemNight = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val effective = if (mode == ThemeMode.SYSTEM) {
            if (systemNight) ThemeMode.DARK else ThemeMode.LIGHT
        } else {
            mode
        }
        val accentHex = effective.resolvedThemeAccentHex(systemNight).toInt()
        return when (effective) {
            ThemeMode.OLED_BLACK -> WidgetThemeColors(
                background = Color.BLACK,
                surface = Color.parseColor("#0D0D10"),
                textPrimary = Color.WHITE,
                textMuted = Color.parseColor("#8E95A3"),
                emptyTile = Color.parseColor("#1A1A20"),
                freeDayDot = Color.parseColor("#5A6070"),
                isDark = true,
                accent = accentHex,
            )
            ThemeMode.DARK_MIDNIGHT -> WidgetThemeColors(
                background = Color.parseColor("#0B1220"),
                surface = Color.parseColor("#131E33"),
                textPrimary = Color.parseColor("#F1F5F9"),
                textMuted = Color.parseColor("#94A8C4"),
                emptyTile = Color.parseColor("#1B2B47"),
                freeDayDot = Color.parseColor("#647D9E"),
                isDark = true,
                accent = accentHex,
            )
            ThemeMode.DARK_NORD -> WidgetThemeColors(
                background = Color.parseColor("#242933"),
                surface = Color.parseColor("#2E3440"),
                textPrimary = Color.parseColor("#ECEFF4"),
                textMuted = Color.parseColor("#A5B1C6"),
                emptyTile = Color.parseColor("#3B4252"),
                freeDayDot = Color.parseColor("#7B88A1"),
                isDark = true,
                accent = accentHex,
            )
            ThemeMode.DARK_FOREST -> WidgetThemeColors(
                background = Color.parseColor("#0B140F"),
                surface = Color.parseColor("#122019"),
                textPrimary = Color.parseColor("#ECFDF5"),
                textMuted = Color.parseColor("#8FB09C"),
                emptyTile = Color.parseColor("#1A2E24"),
                freeDayDot = Color.parseColor("#628571"),
                isDark = true,
                accent = accentHex,
            )
            ThemeMode.DARK_PLUM -> WidgetThemeColors(
                background = Color.parseColor("#120D1A"),
                surface = Color.parseColor("#1C1528"),
                textPrimary = Color.parseColor("#F5F3FF"),
                textMuted = Color.parseColor("#A99BC2"),
                emptyTile = Color.parseColor("#281E3A"),
                freeDayDot = Color.parseColor("#8371A3"),
                isDark = true,
                accent = accentHex,
            )
            ThemeMode.DARK_EMBER -> WidgetThemeColors(
                background = Color.parseColor("#140F0C"),
                surface = Color.parseColor("#201813"),
                textPrimary = Color.parseColor("#FAF5F0"),
                textMuted = Color.parseColor("#B59F8E"),
                emptyTile = Color.parseColor("#2E221B"),
                freeDayDot = Color.parseColor("#8C7362"),
                isDark = true,
                accent = accentHex,
            )
            ThemeMode.DARK_CRIMSON -> WidgetThemeColors(
                background = Color.parseColor("#140E11"),
                surface = Color.parseColor("#1F161B"),
                textPrimary = Color.parseColor("#FDF2F4"),
                textMuted = Color.parseColor("#B596A5"),
                emptyTile = Color.parseColor("#2E1F27"),
                freeDayDot = Color.parseColor("#8F6C7D"),
                isDark = true,
                accent = accentHex,
            )
            ThemeMode.DARK -> WidgetThemeColors(
                background = Color.parseColor("#17181C"),
                surface = Color.parseColor("#20222A"),
                textPrimary = Color.parseColor("#F3F4F6"),
                textMuted = Color.parseColor("#9CA3AF"),
                emptyTile = Color.parseColor("#2A2D36"),
                freeDayDot = Color.parseColor("#6B7280"),
                isDark = true,
                accent = accentHex,
            )
            ThemeMode.LIGHT_PAPER -> WidgetThemeColors(
                background = Color.parseColor("#FAF6EE"),
                surface = Color.parseColor("#F2EBDF"),
                textPrimary = Color.parseColor("#292018"),
                textMuted = Color.parseColor("#786B5D"),
                emptyTile = Color.parseColor("#EDE5D8"),
                freeDayDot = Color.parseColor("#A69885"),
                isDark = false,
                accent = accentHex,
            )
            ThemeMode.LIGHT_OCEAN -> WidgetThemeColors(
                background = Color.parseColor("#F5FAFD"),
                surface = Color.parseColor("#E8F1F8"),
                textPrimary = Color.parseColor("#0C2238"),
                textMuted = Color.parseColor("#5A718A"),
                emptyTile = Color.parseColor("#E3EDF6"),
                freeDayDot = Color.parseColor("#8EA5BD"),
                isDark = false,
                accent = accentHex,
            )
            ThemeMode.LIGHT_SAGE -> WidgetThemeColors(
                background = Color.parseColor("#F5FAF7"),
                surface = Color.parseColor("#E7F2EB"),
                textPrimary = Color.parseColor("#132A1D"),
                textMuted = Color.parseColor("#5A7263"),
                emptyTile = Color.parseColor("#E2EFE7"),
                freeDayDot = Color.parseColor("#8DA696"),
                isDark = false,
                accent = accentHex,
            )
            ThemeMode.LIGHT_LAVENDER -> WidgetThemeColors(
                background = Color.parseColor("#F8F6FC"),
                surface = Color.parseColor("#EEEAF7"),
                textPrimary = Color.parseColor("#1F1638"),
                textMuted = Color.parseColor("#6B6285"),
                emptyTile = Color.parseColor("#EAE4F7"),
                freeDayDot = Color.parseColor("#9C91B8"),
                isDark = false,
                accent = accentHex,
            )
            ThemeMode.LIGHT_ROSE -> WidgetThemeColors(
                background = Color.parseColor("#FDF6F8"),
                surface = Color.parseColor("#F6E9ED"),
                textPrimary = Color.parseColor("#33111C"),
                textMuted = Color.parseColor("#825D6A"),
                emptyTile = Color.parseColor("#F5E5EA"),
                freeDayDot = Color.parseColor("#B8919E"),
                isDark = false,
                accent = accentHex,
            )
            ThemeMode.LIGHT, ThemeMode.SYSTEM -> WidgetThemeColors(
                background = Color.WHITE,
                surface = Color.parseColor("#F3F4F6"),
                textPrimary = Color.parseColor("#0F172A"),
                textMuted = Color.parseColor("#64748B"),
                emptyTile = Color.parseColor("#EBEDF0"),
                freeDayDot = Color.parseColor("#9AA3B2"),
                isDark = false,
                accent = accentHex,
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

            val systemNight = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
            val colorPhaseContext = com.meatproxy.habittracker.core.domain.engine.ColorPhaseContext(
                defaultPreset = prefs.colorPhasePreset,
                themeAccentHex = prefs.themeMode.resolvedThemeAccentHex(systemNight),
                applyToAtLeast = prefs.applyColorPhaseToAtLeast,
                isDark = prefs.themeMode.resolvedIsDark(systemNight),
            )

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
                    colorPhaseContext = colorPhaseContext,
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

    fun observeTodayTasks(
        context: Context,
        widgetOverride: ThemeMode = ThemeMode.SYSTEM,
    ): Flow<Triple<List<com.meatproxy.habittracker.core.domain.model.TaskItem>, Int, WidgetThemeColors>> {
        val ep = entryPoint(context)
        return combine(
            ep.taskRepository().observeActiveTasks(),
            ep.userPreferencesRepository().preferences,
        ) { allTasks, prefs ->
            val todayEpoch = ep.dateProvider().today().toEpochDay()
            val todayTasks = allTasks.filter { it.dueEpochDay == todayEpoch }
                .sortedWith(compareBy<com.meatproxy.habittracker.core.domain.model.TaskItem> { it.isDone }.thenBy { it.priority.level })
            val overdueCount = allTasks.count { !it.isDone && it.dueEpochDay != null && it.dueEpochDay < todayEpoch }
            val theme = resolveEffectiveThemeColors(context, widgetOverride, prefs.themeMode)
            Triple(todayTasks, overdueCount, theme)
        }
    }

    suspend fun loadTheme(context: Context): WidgetThemeColors {
        val prefs = entryPoint(context).userPreferencesRepository().preferences.first()
        return resolveThemeColors(context, prefs.themeMode)
    }

    fun observeCombinedAgenda(
        context: Context,
        widgetOverride: ThemeMode = ThemeMode.SYSTEM,
    ): Flow<Triple<List<WidgetHabitSnapshot>, List<com.meatproxy.habittracker.core.domain.model.TaskItem>, WidgetThemeColors>> {
        val ep = entryPoint(context)
        return combine(
            observeTodayHabits(context),
            ep.taskRepository().observeActiveTasks(),
            ep.userPreferencesRepository().preferences,
        ) { habits, allTasks, prefs ->
            val todayEpoch = ep.dateProvider().today().toEpochDay()
            val todayTasks = allTasks.filter { it.dueEpochDay == todayEpoch }
                .sortedWith(compareBy<com.meatproxy.habittracker.core.domain.model.TaskItem> { it.isDone }.thenBy { it.priority.level })
            val theme = resolveEffectiveThemeColors(context, widgetOverride, prefs.themeMode)
            Triple(habits, todayTasks, theme)
        }
    }
}
