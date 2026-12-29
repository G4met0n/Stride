package com.meatproxy.habittracker.core.domain.engine

import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.RecurrenceAnchor
import com.meatproxy.habittracker.core.domain.model.ScheduleType
import com.meatproxy.habittracker.core.domain.model.TaskItem
import java.time.LocalDate
import java.time.YearMonth

/**
 * Pure-Kotlin recurrence calculator for recurring tasks (fixed-schedule and relative after-completion).
 * Always produces a single next logical date strictly after the anchor so missed recurrences
 * never create a backlog pile-up.
 */
object RecurrenceEngine {

    /**
     * Computes the next due [LocalDate] when [task] is completed on logical date [completedOn].
     * Returns null if [task] is non-recurring.
     */
    fun nextDueDate(
        task: TaskItem,
        completedOn: LocalDate,
    ): LocalDate? {
        val type = task.recurrenceType ?: return null
        val interval = task.recurrenceInterval.coerceAtLeast(1).toLong()
        val currentDue = task.dueDate ?: completedOn

        if (task.recurrenceAnchor == RecurrenceAnchor.AFTER_COMPLETION) {
            return when (type) {
                ScheduleType.DAILY -> completedOn.plusDays(1)
                ScheduleType.EVERY_N_DAYS -> completedOn.plusDays(interval)
                ScheduleType.TIMES_PER_WEEK -> completedOn.plusWeeks(interval)
                ScheduleType.TIMES_PER_MONTH -> addMonthsClamped(completedOn, interval)
                ScheduleType.SPECIFIC_WEEKDAYS -> nextMatchingWeekday(completedOn, task.recurrenceDaysMask)
            }
        }

        // FIXED anchor: advance from currentDue until strictly after completedOn
        val base = if (currentDue.isAfter(completedOn)) currentDue else completedOn
        return when (type) {
            ScheduleType.DAILY -> base.plusDays(1)

            ScheduleType.SPECIFIC_WEEKDAYS -> nextMatchingWeekday(base, task.recurrenceDaysMask)

            ScheduleType.EVERY_N_DAYS -> {
                var candidate = currentDue.plusDays(interval)
                while (!candidate.isAfter(completedOn)) {
                    candidate = candidate.plusDays(interval)
                }
                candidate
            }

            ScheduleType.TIMES_PER_WEEK -> {
                var candidate = currentDue.plusWeeks(interval)
                while (!candidate.isAfter(completedOn)) {
                    candidate = candidate.plusWeeks(interval)
                }
                candidate
            }

            ScheduleType.TIMES_PER_MONTH -> {
                val anchorDom = currentDue.dayOfMonth
                var monthsAdded = interval
                var candidate = addMonthsPreservingDom(currentDue, monthsAdded, anchorDom)
                while (!candidate.isAfter(completedOn)) {
                    monthsAdded += interval
                    candidate = addMonthsPreservingDom(currentDue, monthsAdded, anchorDom)
                }
                candidate
            }
        }
    }

    private fun nextMatchingWeekday(afterDate: LocalDate, daysMask: Int): LocalDate {
        val effectiveMask = if ((daysMask and Habit.ALL_DAYS_MASK) == 0) Habit.ALL_DAYS_MASK else daysMask
        for (offset in 1L..7L) {
            val candidate = afterDate.plusDays(offset)
            val bit = 1 shl (candidate.dayOfWeek.value - 1)
            if ((effectiveMask and bit) != 0) {
                return candidate
            }
        }
        return afterDate.plusDays(1)
    }

    private fun addMonthsClamped(date: LocalDate, months: Long): LocalDate =
        addMonthsPreservingDom(date, months, date.dayOfMonth)

    private fun addMonthsPreservingDom(start: LocalDate, months: Long, preferredDom: Int): LocalDate {
        val targetYm = YearMonth.from(start).plusMonths(months)
        val clampedDay = preferredDom.coerceAtMost(targetYm.lengthOfMonth())
        return targetYm.atDay(clampedDay)
    }
}
