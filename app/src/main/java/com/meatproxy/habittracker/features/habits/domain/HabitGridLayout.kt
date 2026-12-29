package com.meatproxy.habittracker.features.habits.domain

import com.meatproxy.habittracker.core.domain.engine.ScheduleEngine
import com.meatproxy.habittracker.core.domain.model.CompletionStatus
import com.meatproxy.habittracker.core.domain.model.DayScheduleState
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitCompletion
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

data class HeatmapCell(
    val epochDay: Long,
    val ratio: Float,
    val isFreeDay: Boolean,
    val isRelapse: Boolean,
    val isToday: Boolean,
    val isFuture: Boolean,
    val isBeforeStart: Boolean,
    val overrideColorHex: Long? = null,
)

data class MonthCalendarCell(
    val dayOfMonth: Int?, // null = leading/trailing empty slot
    val epochDay: Long?,
    val ratio: Float = 0f,
    val isFreeDay: Boolean = false,
    val isRelapse: Boolean = false,
    val isToday: Boolean = false,
    val isFuture: Boolean = false,
    val overrideColorHex: Long? = null,
)

/**
 * Pure-Kotlin grid builders for HabitKit's GitHub-style heatmap and Month Comparison calendars.
 */
object HabitGridLayout {

    /**
     * Builds a column-major list of weeks (each column has 7 rows aligned to [firstDayOfWeek])
     * with [today] placed in the rightmost column.
     */
    fun buildHeatmapWeeks(
        habit: Habit,
        completionsByDay: Map<Long, HabitCompletion>,
        today: LocalDate,
        firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
        weekCount: Int = 52,
    ): List<List<HeatmapCell>> {
        val currentWeekStart = ScheduleEngine.weekStartFor(today, firstDayOfWeek)
        val firstWeekStart = currentWeekStart.minusWeeks((weekCount - 1).toLong())
        val todayEpoch = today.toEpochDay()

        return List(weekCount) { weekIndex ->
            val weekStart = firstWeekStart.plusWeeks(weekIndex.toLong())
            List(7) { dayOffset ->
                val date = weekStart.plusDays(dayOffset.toLong())
                val epochDay = date.toEpochDay()
                val isFuture = epochDay > todayEpoch
                val completion = completionsByDay[epochDay]
                val state = ScheduleEngine.dayState(habit, date, completionsByDay, firstDayOfWeek)
                val overrideColor = if (!isFuture && completion != null &&
                    completion.status != CompletionStatus.SKIPPED_FREE_DAY &&
                    completion.status != CompletionStatus.RELAPSE
                ) {
                    com.meatproxy.habittracker.core.domain.engine.ColorPhaseEngine.resolveColorHex(habit, completion.value)
                } else {
                    null
                }

                HeatmapCell(
                    epochDay = epochDay,
                    ratio = if (isFuture) 0f else ScheduleEngine.completionRatio(habit, date, completion),
                    isFreeDay = !isFuture && state == DayScheduleState.FREE_REST_DAY,
                    isRelapse = !isFuture && completion?.status == CompletionStatus.RELAPSE,
                    isToday = epochDay == todayEpoch,
                    isFuture = isFuture,
                    isBeforeStart = state == DayScheduleState.BEFORE_START,
                    overrideColorHex = overrideColor,
                )
            }
        }
    }

    /**
     * Builds a 7-column calendar grid for [yearMonth] aligned to [firstDayOfWeek].
     */
    fun buildMonthCalendar(
        habit: Habit,
        completionsByDay: Map<Long, HabitCompletion>,
        yearMonth: YearMonth,
        today: LocalDate,
        firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
    ): List<MonthCalendarCell> {
        val firstOfMonth = yearMonth.atDay(1)
        val leadingEmpty = (firstOfMonth.dayOfWeek.value - firstDayOfWeek.value + 7) % 7
        val daysInMonth = yearMonth.lengthOfMonth()
        val todayEpoch = today.toEpochDay()

        val cells = ArrayList<MonthCalendarCell>(leadingEmpty + daysInMonth)
        repeat(leadingEmpty) {
            cells += MonthCalendarCell(dayOfMonth = null, epochDay = null)
        }
        for (day in 1..daysInMonth) {
            val date = yearMonth.atDay(day)
            val epochDay = date.toEpochDay()
            val isFuture = epochDay > todayEpoch
            val completion = completionsByDay[epochDay]
            val state = ScheduleEngine.dayState(habit, date, completionsByDay, firstDayOfWeek)
            val overrideColor = if (!isFuture && completion != null &&
                completion.status != CompletionStatus.SKIPPED_FREE_DAY &&
                completion.status != CompletionStatus.RELAPSE
            ) {
                com.meatproxy.habittracker.core.domain.engine.ColorPhaseEngine.resolveColorHex(habit, completion.value)
            } else {
                null
            }
            cells += MonthCalendarCell(
                dayOfMonth = day,
                epochDay = epochDay,
                ratio = if (isFuture) 0f else ScheduleEngine.completionRatio(habit, date, completion),
                isFreeDay = !isFuture && state == DayScheduleState.FREE_REST_DAY,
                isRelapse = !isFuture && completion?.status == CompletionStatus.RELAPSE,
                isToday = epochDay == todayEpoch,
                isFuture = isFuture,
                overrideColorHex = overrideColor,
            )
        }
        return cells
    }
}
