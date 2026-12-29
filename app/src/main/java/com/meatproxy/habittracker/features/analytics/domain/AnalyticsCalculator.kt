package com.meatproxy.habittracker.features.analytics.domain

import com.meatproxy.habittracker.core.domain.engine.HabitScoreEngine
import com.meatproxy.habittracker.core.domain.engine.ScheduleEngine
import com.meatproxy.habittracker.core.domain.engine.StreakEngine
import com.meatproxy.habittracker.core.domain.model.CompletionStatus
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitCompletion
import com.meatproxy.habittracker.core.domain.model.HabitType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

data class MonthlyBarPoint(
    val yearMonth: YearMonth,
    val completedDays: Int,
    val daysInMonth: Int,
) {
    val ratio: Float get() = (completedDays.toFloat() / daysInMonth.coerceAtLeast(1)).coerceIn(0f, 1f)
}

data class YearWrappedSummary(
    val year: Int,
    val totalCheckIns: Int,
    val activeDaysCount: Int,
    val longestStreak: Int,
    val longestStreakHabitName: String?,
    val topHabitName: String?,
    val topHabitConsistency: Double,
    val overallScore: Double,
    val levelTitle: String,
    val activeHabitCount: Int,
)

/**
 * Pure-Kotlin analytics calculations for monthly completion charts, measurable averages,
 * and Year-in-Review ("Wrapped") summaries.
 */
object AnalyticsCalculator {

    fun monthlyCompletionBars(
        habit: Habit,
        completions: List<HabitCompletion>,
        today: LocalDate,
        monthCount: Int = 6,
    ): List<MonthlyBarPoint> {
        val byDay = completions.associateBy { it.epochDay }
        val currentMonth = YearMonth.from(today)
        val todayEpoch = today.toEpochDay()

        return (monthCount - 1 downTo 0).map { offset ->
            val ym = currentMonth.minusMonths(offset.toLong())
            val start = ym.atDay(1).toEpochDay()
            val end = minOf(ym.atEndOfMonth().toEpochDay(), todayEpoch)
            var count = 0
            if (end >= start) {
                for (day in start..end) {
                    val date = LocalDate.ofEpochDay(day)
                    if (ScheduleEngine.isDayFulfilled(habit, date, byDay[day])) {
                        count++
                    }
                }
            }
            MonthlyBarPoint(
                yearMonth = ym,
                completedDays = count,
                daysInMonth = ym.lengthOfMonth(),
            )
        }
    }

    fun averageLoggedValue(
        habit: Habit,
        completions: List<HabitCompletion>,
    ): Double? {
        if (habit.type != HabitType.COUNTED && habit.type != HabitType.MEASURABLE) return null
        val valid = completions.filter {
            it.status != CompletionStatus.SKIPPED_FREE_DAY &&
                it.status != CompletionStatus.RELAPSE &&
                it.value > 0.0
        }
        if (valid.isEmpty()) return null
        return valid.sumOf { it.value } / valid.size
    }

    fun buildYearWrapped(
        year: Int,
        habits: List<Habit>,
        completionsByHabit: Map<String, List<HabitCompletion>>,
        today: LocalDate,
        firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
    ): YearWrappedSummary {
        val activeHabits = habits.filter { !it.isArchived }
        val yearStart = LocalDate.of(year, 1, 1).toEpochDay()
        val yearEnd = minOf(LocalDate.of(year, 12, 31).toEpochDay(), today.toEpochDay())

        var totalCheckIns = 0
        val activeDays = mutableSetOf<Long>()
        var bestStreak = 0
        var bestStreakHabitName: String? = null
        var topHabitName: String? = null
        var topConsistency = -1.0

        for (habit in activeHabits) {
            val allLogs = completionsByHabit[habit.id].orEmpty()
            val yearLogs = allLogs.filter { it.epochDay in yearStart..yearEnd }

            for (log in yearLogs) {
                if (ScheduleEngine.isDayFulfilled(habit, log.date, log)) {
                    totalCheckIns++
                    activeDays += log.epochDay
                }
            }

            val streak = StreakEngine.calculate(habit, allLogs, today, firstDayOfWeek)
            if (streak.bestStreak > bestStreak) {
                bestStreak = streak.bestStreak
                bestStreakHabitName = habit.name
            }
            if (streak.consistencyPercent > topConsistency) {
                topConsistency = streak.consistencyPercent
                topHabitName = habit.name
            }
        }

        val overall = HabitScoreEngine.calculateOverallScore(activeHabits, completionsByHabit, today, firstDayOfWeek)

        return YearWrappedSummary(
            year = year,
            totalCheckIns = totalCheckIns,
            activeDaysCount = activeDays.size,
            longestStreak = bestStreak,
            longestStreakHabitName = bestStreakHabitName,
            topHabitName = topHabitName,
            topHabitConsistency = topConsistency.coerceAtLeast(0.0),
            overallScore = overall.score,
            levelTitle = overall.level.title,
            activeHabitCount = activeHabits.size,
        )
    }
}
