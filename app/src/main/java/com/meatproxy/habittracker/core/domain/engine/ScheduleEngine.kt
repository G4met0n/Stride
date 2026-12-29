package com.meatproxy.habittracker.core.domain.engine

import com.meatproxy.habittracker.core.domain.model.CompletionStatus
import com.meatproxy.habittracker.core.domain.model.DayScheduleState
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitCompletion
import com.meatproxy.habittracker.core.domain.model.HabitType
import com.meatproxy.habittracker.core.domain.model.ScheduleType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * Pure-Kotlin scheduling engine determining active vs. free/rest days and completion ratios.
 * Uses calendar-day [LocalDate] / epochDay exclusively so timezone and DST changes never shift dates.
 */
object ScheduleEngine {

    /**
     * Returns the first date of the week containing [date], respecting any [firstDayOfWeek].
     */
    fun weekStartFor(date: LocalDate, firstDayOfWeek: DayOfWeek): LocalDate {
        val diff = (date.dayOfWeek.value - firstDayOfWeek.value + 7) % 7
        return date.minusDays(diff.toLong())
    }

    /**
     * Evaluates whether [date] is scheduled, a free/rest day, or before the habit's start date.
     */
    fun dayState(
        habit: Habit,
        date: LocalDate,
        completionsByDay: Map<Long, HabitCompletion>,
        firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
    ): DayScheduleState {
        val epochDay = date.toEpochDay()
        if (epochDay < habit.startEpochDay) return DayScheduleState.BEFORE_START

        val completion = completionsByDay[epochDay]

        return when (habit.scheduleType) {
            ScheduleType.DAILY -> DayScheduleState.SCHEDULED

            ScheduleType.SPECIFIC_WEEKDAYS -> {
                if (habit.isWeekdaySelected(date.dayOfWeek)) {
                    DayScheduleState.SCHEDULED
                } else {
                    DayScheduleState.FREE_REST_DAY
                }
            }

            ScheduleType.EVERY_N_DAYS -> {
                val interval = habit.scheduleTargetCount.coerceAtLeast(1).toLong()
                val delta = epochDay - habit.startEpochDay
                if (delta % interval == 0L) {
                    DayScheduleState.SCHEDULED
                } else {
                    DayScheduleState.FREE_REST_DAY
                }
            }

            ScheduleType.TIMES_PER_WEEK -> {
                if (isDayFulfilled(habit, date, completion)) {
                    return DayScheduleState.SCHEDULED
                }
                val weekStart = weekStartFor(date, firstDayOfWeek)
                val weekEnd = weekStart.plusDays(6)
                val completedOtherDays = countFulfilledInRange(
                    habit = habit,
                    startEpochDay = weekStart.toEpochDay(),
                    endEpochDay = weekEnd.toEpochDay(),
                    completionsByDay = completionsByDay,
                    excludeEpochDay = epochDay,
                )
                if (completedOtherDays >= habit.scheduleTargetCount.coerceAtLeast(1)) {
                    DayScheduleState.FREE_REST_DAY
                } else {
                    DayScheduleState.SCHEDULED
                }
            }

            ScheduleType.TIMES_PER_MONTH -> {
                if (isDayFulfilled(habit, date, completion)) {
                    return DayScheduleState.SCHEDULED
                }
                val ym = YearMonth.from(date)
                val completedOtherDays = countFulfilledInRange(
                    habit = habit,
                    startEpochDay = ym.atDay(1).toEpochDay(),
                    endEpochDay = ym.atEndOfMonth().toEpochDay(),
                    completionsByDay = completionsByDay,
                    excludeEpochDay = epochDay,
                )
                if (completedOtherDays >= habit.scheduleTargetCount.coerceAtLeast(1)) {
                    DayScheduleState.FREE_REST_DAY
                } else {
                    DayScheduleState.SCHEDULED
                }
            }
        }
    }

    /**
     * Returns true if [habit] is considered fulfilled/completed on [date].
     * For [HabitType.QUIT], every day >= startDate without a RELAPSE counts as a clean day.
     */
    fun isDayFulfilled(
        habit: Habit,
        date: LocalDate,
        completion: HabitCompletion?,
    ): Boolean {
        if (date.toEpochDay() < habit.startEpochDay) return false
        return when (habit.type) {
            HabitType.QUIT -> {
                if (completion == null) return true
                if (completion.status == CompletionStatus.RELAPSE) return false
                val cap = habit.dailyCap
                if (cap != null) completion.value <= cap else true
            }
            HabitType.BOOLEAN -> {
                completion != null &&
                    completion.status != CompletionStatus.RELAPSE &&
                    completion.status != CompletionStatus.SKIPPED_FREE_DAY &&
                    completion.value >= habit.targetValue.coerceAtLeast(1e-9)
            }
            HabitType.COUNTED,
            HabitType.MEASURABLE,
            HabitType.DURATION,
            -> {
                if (habit.targetMode == com.meatproxy.habittracker.core.domain.model.TargetMode.AT_MOST) {
                    // For At Most habits, 0 (including unlogged days >= startEpochDay) counts as good
                    // until the user exceeds the configured limit.
                    if (completion == null) return true
                    if (completion.status == CompletionStatus.RELAPSE ||
                        completion.status == CompletionStatus.SKIPPED_FREE_DAY
                    ) {
                        return false
                    }
                    return completion.value >= 0.0 && completion.value <= habit.targetValue.coerceAtLeast(0.0)
                }
                if (completion == null) return false
                if (completion.status == CompletionStatus.RELAPSE ||
                    completion.status == CompletionStatus.SKIPPED_FREE_DAY
                ) {
                    return false
                }
                when (habit.targetMode) {
                    com.meatproxy.habittracker.core.domain.model.TargetMode.AT_LEAST ->
                        completion.value >= habit.targetValue.coerceAtLeast(1e-9)
                    com.meatproxy.habittracker.core.domain.model.TargetMode.AT_MOST ->
                        completion.value >= 0.0 && completion.value <= habit.targetValue.coerceAtLeast(0.0)
                    com.meatproxy.habittracker.core.domain.model.TargetMode.IDEAL_RANGE -> {
                        val diff = kotlin.math.abs(completion.value - habit.targetValue)
                        completion.value > 0.0 && diff <= habit.idealTolerance.coerceAtLeast(0.0)
                    }
                }
            }
        }
    }

    /**
     * Returns true if [habit] has a configured stretch target and [value] meets or exceeds it.
     */
    fun isStretchMet(habit: Habit, value: Double): Boolean {
        val stretch = habit.stretchValue ?: return false
        if (!habit.type.isNumeric) return false
        return when (habit.targetMode) {
            com.meatproxy.habittracker.core.domain.model.TargetMode.AT_LEAST ->
                stretch > habit.targetValue && value >= stretch
            com.meatproxy.habittracker.core.domain.model.TargetMode.AT_MOST ->
                stretch >= 0.0 && stretch < habit.targetValue && value >= 0.0 && value <= stretch
            com.meatproxy.habittracker.core.domain.model.TargetMode.IDEAL_RANGE -> false
        }
    }

    /**
     * Returns normalized completion quality in [0f..1f] for heatmap shading.
     * - [TargetMode.AT_LEAST]: more is better (1.0f at >= target).
     * - [TargetMode.AT_MOST]: less is better (1.0f at 0/unlogged, stays strong up to target, degrades above target).
     * - [TargetMode.IDEAL_RANGE]: both under-target and over-target deviations reduce the score symmetrically.
     */
    fun completionRatio(
        habit: Habit,
        date: LocalDate,
        completion: HabitCompletion?,
    ): Float {
        if (date.toEpochDay() < habit.startEpochDay) return 0f
        return when (habit.type) {
            HabitType.QUIT -> if (isDayFulfilled(habit, date, completion)) 1f else 0f
            HabitType.BOOLEAN -> if (isDayFulfilled(habit, date, completion)) 1f else 0f
            HabitType.COUNTED,
            HabitType.MEASURABLE,
            HabitType.DURATION,
            -> {
                if (completion?.status == CompletionStatus.RELAPSE ||
                    completion?.status == CompletionStatus.SKIPPED_FREE_DAY
                ) {
                    return 0f
                }
                when (habit.targetMode) {
                    com.meatproxy.habittracker.core.domain.model.TargetMode.AT_LEAST -> {
                        if (completion == null || completion.value <= 0.0) return 0f
                        val target = habit.targetValue.coerceAtLeast(1e-9)
                        (completion.value / target).toFloat().coerceIn(0f, 1f)
                    }
                    com.meatproxy.habittracker.core.domain.model.TargetMode.AT_MOST -> {
                        // Unlogged day >= startEpochDay has implicit value 0.0 -> optimal (1f) until exceeded.
                        val value = (completion?.value ?: 0.0).coerceAtLeast(0.0)
                        val target = habit.targetValue.coerceAtLeast(0.0)
                        if (target <= 0.0) {
                            if (value <= 0.0) 1f else 0.12f
                        } else if (value <= target) {
                            // 0 -> 1.0f (best), target -> 0.72f (still clearly fulfilled)
                            val frac = (value / target).coerceIn(0.0, 1.0)
                            (1.0 - frac * 0.28).toFloat()
                        } else {
                            // Over limit -> degrades sharply as value exceeds target
                            val excess = value - target
                            val spread = target.coerceAtLeast(1.0)
                            (0.45 - (excess / spread) * 0.35).toFloat().coerceIn(0.08f, 0.45f)
                        }
                    }
                    com.meatproxy.habittracker.core.domain.model.TargetMode.IDEAL_RANGE -> {
                        if (completion == null || completion.value <= 0.0) return 0f
                        val target = habit.targetValue.coerceAtLeast(1e-9)
                        val diff = kotlin.math.abs(completion.value - target)
                        val tol = habit.idealTolerance.coerceAtLeast(0.0)
                        if (diff <= tol) {
                            1f
                        } else {
                            val excess = diff - tol
                            val maxSpread = (target * 0.5).coerceAtLeast(1.0)
                            (1.0 - (excess / maxSpread)).toFloat().coerceIn(0.08f, 1f)
                        }
                    }
                }
            }
        }
    }

    /**
     * Returns true if reminders should be suppressed on [date] (already completed or free/rest day).
     */
    fun shouldSuppressReminder(
        habit: Habit,
        date: LocalDate,
        completionsByDay: Map<Long, HabitCompletion>,
        firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
    ): Boolean {
        if (habit.isArchived) return true
        val state = dayState(habit, date, completionsByDay, firstDayOfWeek)
        if (state != DayScheduleState.SCHEDULED) return true
        // Quit and At Most habits stay active throughout the day so reminders still check in
        if (habit.type == HabitType.QUIT ||
            (habit.type.isNumeric && habit.targetMode == com.meatproxy.habittracker.core.domain.model.TargetMode.AT_MOST)
        ) {
            return false
        }
        return isDayFulfilled(habit, date, completionsByDay[date.toEpochDay()])
    }

    internal fun countFulfilledInRange(
        habit: Habit,
        startEpochDay: Long,
        endEpochDay: Long,
        completionsByDay: Map<Long, HabitCompletion>,
        excludeEpochDay: Long? = null,
    ): Int {
        var count = 0
        for (day in startEpochDay..endEpochDay) {
            if (day == excludeEpochDay) continue
            val completion = completionsByDay[day]
            if (isDayFulfilled(habit, LocalDate.ofEpochDay(day), completion)) {
                count++
            }
        }
        return count
    }
}
