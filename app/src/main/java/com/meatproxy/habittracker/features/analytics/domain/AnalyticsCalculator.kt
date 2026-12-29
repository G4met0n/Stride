package com.meatproxy.habittracker.features.analytics.domain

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
    val averageConsistencyPercent: Double,
    val activeHabitCount: Int,
)

/**
 * Pure-Kotlin analytics calculations for monthly completion charts, measurable averages,
 * and yearly habit summaries.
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
        if (habit.type != HabitType.COUNTED && habit.type != HabitType.MEASURABLE && habit.type != HabitType.DURATION) return null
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
        var consistencySum = 0.0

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
            consistencySum += streak.consistencyPercent
            if (streak.bestStreak > bestStreak) {
                bestStreak = streak.bestStreak
                bestStreakHabitName = habit.name
            }
            if (streak.consistencyPercent > topConsistency) {
                topConsistency = streak.consistencyPercent
                topHabitName = habit.name
            }
        }

        val avgConsistency = if (activeHabits.isNotEmpty()) consistencySum / activeHabits.size else 0.0

        return YearWrappedSummary(
            year = year,
            totalCheckIns = totalCheckIns,
            activeDaysCount = activeDays.size,
            longestStreak = bestStreak,
            longestStreakHabitName = bestStreakHabitName,
            topHabitName = topHabitName,
            topHabitConsistency = topConsistency.coerceAtLeast(0.0),
            averageConsistencyPercent = avgConsistency,
            activeHabitCount = activeHabits.size,
        )
    }

    /**
     * Builds a combined GitHub-style daily activity heatmap across all habits, completed tasks, and focus sessions.
     */
    fun buildCombinedActivityHeatmap(
        habits: List<Habit>,
        completions: List<HabitCompletion>,
        tasks: List<com.meatproxy.habittracker.core.domain.model.TaskItem>,
        focusSessions: List<com.meatproxy.habittracker.core.domain.model.FocusSession>,
        today: LocalDate,
        firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
        weekCount: Int = 52,
    ): List<List<com.meatproxy.habittracker.features.habits.domain.HeatmapCell>> {
        val habitMap = habits.filter { !it.isArchived }.associateBy { it.id }
        val countsByDay = mutableMapOf<Long, Int>()

        for (c in completions) {
            val h = habitMap[c.habitId] ?: continue
            if (ScheduleEngine.isDayFulfilled(h, c.date, c)) {
                countsByDay[c.epochDay] = (countsByDay[c.epochDay] ?: 0) + 1
            }
        }
        for (t in tasks) {
            if (t.isDone && t.completedEpochDay != null) {
                countsByDay[t.completedEpochDay] = (countsByDay[t.completedEpochDay] ?: 0) + 1
            }
        }
        for (s in focusSessions) {
            if (s.elapsedSeconds >= 60) {
                countsByDay[s.logicalEpochDay] = (countsByDay[s.logicalEpochDay] ?: 0) + 1
            }
        }

        val maxCount = (countsByDay.values.maxOrNull() ?: 1).coerceAtLeast(1)
        val currentWeekStart = ScheduleEngine.weekStartFor(today, firstDayOfWeek)
        val firstWeekStart = currentWeekStart.minusWeeks((weekCount - 1).toLong())
        val todayEpoch = today.toEpochDay()

        return List(weekCount) { weekIndex ->
            val weekStart = firstWeekStart.plusWeeks(weekIndex.toLong())
            List(7) { dayOffset ->
                val date = weekStart.plusDays(dayOffset.toLong())
                val epochDay = date.toEpochDay()
                val isFuture = epochDay > todayEpoch
                val count = if (isFuture) 0 else (countsByDay[epochDay] ?: 0)
                val ratio = if (count <= 0) 0f else (count.toFloat() / maxCount).coerceIn(0.2f, 1f)
                com.meatproxy.habittracker.features.habits.domain.HeatmapCell(
                    epochDay = epochDay,
                    ratio = ratio,
                    isFreeDay = false,
                    isRelapse = false,
                    isToday = epochDay == todayEpoch,
                    isFuture = isFuture,
                    isBeforeStart = false,
                )
            }
        }
    }

    /**
     * Computes a 24-bucket (hour 0..23) time-of-day completion distribution from habit & task completion timestamps.
     */
    fun timeOfDayDistribution(
        completions: List<HabitCompletion>,
        tasks: List<com.meatproxy.habittracker.core.domain.model.TaskItem>,
        zoneId: java.time.ZoneId,
    ): List<Int> {
        val buckets = IntArray(24)
        for (c in completions) {
            if (c.updatedAtEpochMs > 0L && c.status == CompletionStatus.COMPLETED) {
                val hour = java.time.Instant.ofEpochMilli(c.updatedAtEpochMs).atZone(zoneId).hour
                buckets[hour]++
            }
        }
        for (t in tasks) {
            val doneAt = t.completedAtEpochMs
            if (t.isDone && doneAt != null && doneAt > 0L) {
                val hour = java.time.Instant.ofEpochMilli(doneAt).atZone(zoneId).hour
                buckets[hour]++
            }
        }
        return buckets.toList()
    }

    /**
     * Aggregates total focus hours grouped by Project name (including "Unassigned").
     */
    fun focusHoursByProject(
        sessions: List<com.meatproxy.habittracker.core.domain.model.FocusSession>,
        projects: List<com.meatproxy.habittracker.core.domain.model.Project>,
    ): List<Pair<String, Double>> {
        val projMap = projects.associateBy { it.id }
        val secondsByName = mutableMapOf<String, Long>()
        for (s in sessions) {
            val name = s.projectId?.let { projMap[it]?.name } ?: "Unassigned"
            secondsByName[name] = (secondsByName[name] ?: 0L) + s.elapsedSeconds.coerceAtLeast(0)
        }
        return secondsByName.entries
            .map { (name, secs) -> name to (secs / 3600.0) }
            .sortedByDescending { it.second }
    }

    /**
     * Aggregates total focus hours grouped by Tag name across linked habits and tasks.
     */
    fun focusHoursByTag(
        sessions: List<com.meatproxy.habittracker.core.domain.model.FocusSession>,
        tags: List<com.meatproxy.habittracker.core.domain.model.Category>,
        habitTagMap: Map<String, Set<String>>,
        taskTagMap: Map<String, Set<String>>,
    ): List<Pair<String, Double>> {
        val tagNameMap = tags.associate { it.id to it.name }
        val secondsByTag = mutableMapOf<String, Long>()
        for (s in sessions) {
            val ownerId = s.ownerId ?: continue
            val tagIds = when (s.ownerType) {
                com.meatproxy.habittracker.core.domain.model.EntityOwnerType.HABIT -> habitTagMap[ownerId].orEmpty()
                com.meatproxy.habittracker.core.domain.model.EntityOwnerType.TASK -> taskTagMap[ownerId].orEmpty()
                null -> emptySet()
            }
            for (tid in tagIds) {
                val name = tagNameMap[tid] ?: continue
                secondsByTag[name] = (secondsByTag[name] ?: 0L) + s.elapsedSeconds.coerceAtLeast(0)
            }
        }
        return secondsByTag.entries
            .map { (name, secs) -> name to (secs / 3600.0) }
            .sortedByDescending { it.second }
    }
}
