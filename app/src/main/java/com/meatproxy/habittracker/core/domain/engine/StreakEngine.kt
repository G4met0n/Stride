package com.meatproxy.habittracker.core.domain.engine

import com.meatproxy.habittracker.core.domain.model.CompletionStatus
import com.meatproxy.habittracker.core.domain.model.DayScheduleState
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitCompletion
import com.meatproxy.habittracker.core.domain.model.HabitType
import com.meatproxy.habittracker.core.domain.model.ScheduleType
import com.meatproxy.habittracker.core.domain.model.StreakSummary
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.max

/**
 * Pure-Kotlin strict streak and consistency engine.
 * - Non-scheduled days (e.g. off-weekdays or post-quota days) are naturally neutral; manual rest-day skips are not supported.
 * - An uncompleted logical "today" is pending until the logical day rolls over; missing any past scheduled day resets the streak cleanly to 0.
 * - Quit habits automatically accumulate clean days and reset on RELAPSE without erasing best streak history.
 * - Weekly/Monthly frequency goals count consecutive fulfilled periods respecting [firstDayOfWeek].
 */
object StreakEngine {

    fun calculate(
        habit: Habit,
        completions: List<HabitCompletion>,
        today: LocalDate,
        firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
    ): StreakSummary {
        val completionsByDay = completions.associateBy { it.epochDay }
        val todayEpoch = today.toEpochDay()

        if (todayEpoch < habit.startEpochDay) {
            return StreakSummary(
                currentStreak = 0,
                bestStreak = 0,
                totalCompletions = 0,
                isCompletedToday = false,
                consistencyPercent = 0.0,
            )
        }

        return when {
            habit.type == HabitType.QUIT -> calculateQuitStreak(habit, completionsByDay, todayEpoch)
            habit.scheduleType == ScheduleType.TIMES_PER_WEEK ->
                calculateWeeklyPeriodStreak(habit, completionsByDay, today, firstDayOfWeek)
            habit.scheduleType == ScheduleType.TIMES_PER_MONTH ->
                calculateMonthlyPeriodStreak(habit, completionsByDay, today)
            else -> calculateDailyBasedStreak(habit, completionsByDay, today, firstDayOfWeek)
        }
    }

    private fun calculateQuitStreak(
        habit: Habit,
        completionsByDay: Map<Long, HabitCompletion>,
        todayEpoch: Long,
    ): StreakSummary {
        var running = 0
        var best = 0
        var totalClean = 0
        var totalDays = 0

        for (day in habit.startEpochDay..todayEpoch) {
            totalDays++
            val completion = completionsByDay[day]
            val clean = ScheduleEngine.isDayFulfilled(habit, LocalDate.ofEpochDay(day), completion)
            if (!clean) {
                running = 0
            } else {
                running++
                totalClean++
                if (running > best) best = running
            }
        }

        val isCleanToday = ScheduleEngine.isDayFulfilled(habit, LocalDate.ofEpochDay(todayEpoch), completionsByDay[todayEpoch])
        val consistency = if (totalDays > 0) (totalClean.toDouble() / totalDays) * 100.0 else 0.0

        return StreakSummary(
            currentStreak = running,
            bestStreak = best,
            totalCompletions = totalClean,
            isCompletedToday = isCleanToday,
            consistencyPercent = consistency,
        )
    }

    private fun calculateDailyBasedStreak(
        habit: Habit,
        completionsByDay: Map<Long, HabitCompletion>,
        today: LocalDate,
        firstDayOfWeek: DayOfWeek,
    ): StreakSummary {
        val todayEpoch = today.toEpochDay()
        var running = 0
        var best = 0
        var totalCompletions = 0
        var scheduledCount = 0
        var scheduledCompleted = 0

        for (day in habit.startEpochDay..todayEpoch) {
            val date = LocalDate.ofEpochDay(day)
            val completion = completionsByDay[day]
            val fulfilled = ScheduleEngine.isDayFulfilled(habit, date, completion)
            val state = ScheduleEngine.dayState(habit, date, completionsByDay, firstDayOfWeek)

            if (fulfilled) {
                totalCompletions++
            }

            when (state) {
                DayScheduleState.BEFORE_START -> Unit
                DayScheduleState.FREE_REST_DAY -> {
                    // Rest days never break a streak; bonus completions still add to it.
                    if (fulfilled) {
                        running++
                        best = max(best, running)
                    }
                }
                DayScheduleState.SCHEDULED -> {
                    if (fulfilled) {
                        running++
                        best = max(best, running)
                        scheduledCount++
                        scheduledCompleted++
                    } else if (day < todayEpoch) {
                        // Missed a past scheduled day -> breaks streak & counts in denominator
                        running = 0
                        scheduledCount++
                    }
                    // If day == todayEpoch and not yet completed: grace period until midnight.
                }
            }
        }

        val isCompletedToday = ScheduleEngine.isDayFulfilled(habit, today, completionsByDay[todayEpoch])
        val consistency = if (scheduledCount > 0) {
            (scheduledCompleted.toDouble() / scheduledCount) * 100.0
        } else {
            0.0
        }

        return StreakSummary(
            currentStreak = running,
            bestStreak = best,
            totalCompletions = totalCompletions,
            isCompletedToday = isCompletedToday,
            consistencyPercent = consistency,
        )
    }

    /**
     * Pure-Kotlin helper that restores a habit's [currentStartEpochDay] forward after deleting
     * backfilled completions prior to [createdEpochDay], preventing deleted past entries from
     * permanently inflating the consistency denominator.
     */
    fun reconcileStartEpochDay(
        currentStartEpochDay: Long,
        createdEpochDay: Long?,
        earliestCompletionEpochDay: Long?,
    ): Long {
        if (createdEpochDay == null) return currentStartEpochDay
        val desired = minOf(createdEpochDay, earliestCompletionEpochDay ?: createdEpochDay)
        return if (currentStartEpochDay < desired) desired else currentStartEpochDay
    }

    private fun calculateWeeklyPeriodStreak(
        habit: Habit,
        completionsByDay: Map<Long, HabitCompletion>,
        today: LocalDate,
        firstDayOfWeek: DayOfWeek,
    ): StreakSummary {
        val target = habit.scheduleTargetCount.coerceAtLeast(1)
        val firstWeekStart = ScheduleEngine.weekStartFor(habit.startDate, firstDayOfWeek)
        val currentWeekStart = ScheduleEngine.weekStartFor(today, firstDayOfWeek)

        var runningPeriods = 0
        var bestPeriods = 0
        var totalCompletions = 0
        var evaluatedPeriods = 0
        var metPeriods = 0

        var weekStart = firstWeekStart
        while (!weekStart.isAfter(currentWeekStart)) {
            val weekEnd = weekStart.plusDays(6)
            val rangeStart = maxOf(weekStart.toEpochDay(), habit.startEpochDay)
            val rangeEnd = minOf(weekEnd.toEpochDay(), today.toEpochDay())

            val count = ScheduleEngine.countFulfilledInRange(
                habit = habit,
                startEpochDay = rangeStart,
                endEpochDay = rangeEnd,
                completionsByDay = completionsByDay,
            )
            totalCompletions += count

            val isCurrentWeek = weekStart == currentWeekStart
            val availableDaysInWeek = (weekEnd.toEpochDay() - rangeStart + 1L).toInt().coerceAtLeast(1)
            val effectiveTarget = if (weekStart == firstWeekStart && habit.startEpochDay > weekStart.toEpochDay()) {
                minOf(target, availableDaysInWeek)
            } else {
                target
            }
            val met = count >= effectiveTarget

            if (met) {
                runningPeriods++
                bestPeriods = max(bestPeriods, runningPeriods)
                evaluatedPeriods++
                metPeriods++
            } else if (!isCurrentWeek) {
                runningPeriods = 0
                evaluatedPeriods++
            }
            weekStart = weekStart.plusWeeks(1)
        }

        val isCompletedToday = ScheduleEngine.isDayFulfilled(habit, today, completionsByDay[today.toEpochDay()])
        val consistency = if (evaluatedPeriods > 0) {
            (metPeriods.toDouble() / evaluatedPeriods) * 100.0
        } else {
            0.0
        }

        return StreakSummary(
            currentStreak = runningPeriods,
            bestStreak = bestPeriods,
            totalCompletions = totalCompletions,
            isCompletedToday = isCompletedToday,
            consistencyPercent = consistency,
        )
    }

    private fun calculateMonthlyPeriodStreak(
        habit: Habit,
        completionsByDay: Map<Long, HabitCompletion>,
        today: LocalDate,
    ): StreakSummary {
        val target = habit.scheduleTargetCount.coerceAtLeast(1)
        val firstMonth = YearMonth.from(habit.startDate)
        val currentMonth = YearMonth.from(today)

        var runningPeriods = 0
        var bestPeriods = 0
        var totalCompletions = 0
        var evaluatedPeriods = 0
        var metPeriods = 0

        var ym = firstMonth
        while (!ym.isAfter(currentMonth)) {
            val rangeStart = maxOf(ym.atDay(1).toEpochDay(), habit.startEpochDay)
            val monthEndEpoch = ym.atEndOfMonth().toEpochDay()
            val rangeEnd = minOf(monthEndEpoch, today.toEpochDay())

            val count = ScheduleEngine.countFulfilledInRange(
                habit = habit,
                startEpochDay = rangeStart,
                endEpochDay = rangeEnd,
                completionsByDay = completionsByDay,
            )
            totalCompletions += count

            val isCurrentMonth = ym == currentMonth
            val availableDaysInMonth = (monthEndEpoch - rangeStart + 1L).toInt().coerceAtLeast(1)
            val effectiveTarget = if (ym == firstMonth && habit.startEpochDay > ym.atDay(1).toEpochDay()) {
                minOf(target, availableDaysInMonth)
            } else {
                target
            }
            val met = count >= effectiveTarget

            if (met) {
                runningPeriods++
                bestPeriods = max(bestPeriods, runningPeriods)
                evaluatedPeriods++
                metPeriods++
            } else if (!isCurrentMonth) {
                runningPeriods = 0
                evaluatedPeriods++
            }
            ym = ym.plusMonths(1)
        }

        val isCompletedToday = ScheduleEngine.isDayFulfilled(habit, today, completionsByDay[today.toEpochDay()])
        val consistency = if (evaluatedPeriods > 0) {
            (metPeriods.toDouble() / evaluatedPeriods) * 100.0
        } else {
            0.0
        }

        return StreakSummary(
            currentStreak = runningPeriods,
            bestStreak = bestPeriods,
            totalCompletions = totalCompletions,
            isCompletedToday = isCompletedToday,
            consistencyPercent = consistency,
        )
    }
}
