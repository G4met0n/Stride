package com.meatproxy.habittracker.features.journal.domain

import com.meatproxy.habittracker.core.domain.engine.ScheduleEngine
import com.meatproxy.habittracker.core.domain.model.CompletionStatus
import com.meatproxy.habittracker.core.domain.model.DayScheduleState
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitCompletion
import com.meatproxy.habittracker.core.domain.model.HabitType
import java.time.DayOfWeek
import java.time.LocalDate

data class StreakMilestoneEvent(
    val habit: Habit,
    val epochDay: Long,
    val milestoneDays: Int,
)

/**
 * Pure-Kotlin detector that finds streak milestones (7, 14, 21, 30, 50, 100, 200, 365 days)
 * achieved across a habit's history for display in the global Journey Timeline View.
 */
object MilestoneDetector {

    val MILESTONES: Set<Int> = setOf(7, 14, 21, 30, 50, 100, 200, 365)

    fun detectMilestones(
        habit: Habit,
        completions: List<HabitCompletion>,
        today: LocalDate,
        firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
    ): List<StreakMilestoneEvent> {
        val todayEpoch = today.toEpochDay()
        if (todayEpoch < habit.startEpochDay) return emptyList()

        val byDay = completions.associateBy { it.epochDay }
        val events = mutableListOf<StreakMilestoneEvent>()
        var running = 0

        for (day in habit.startEpochDay..todayEpoch) {
            val date = LocalDate.ofEpochDay(day)
            val completion = byDay[day]

            if (habit.type == HabitType.QUIT) {
                if (completion?.status == CompletionStatus.RELAPSE) {
                    running = 0
                } else {
                    running++
                    if (running in MILESTONES) {
                        events += StreakMilestoneEvent(habit = habit, epochDay = day, milestoneDays = running)
                    }
                }
            } else {
                val fulfilled = ScheduleEngine.isDayFulfilled(habit, date, completion)
                val state = ScheduleEngine.dayState(habit, date, byDay, firstDayOfWeek)
                when (state) {
                    DayScheduleState.BEFORE_START -> Unit
                    DayScheduleState.FREE_REST_DAY -> {
                        if (fulfilled) {
                            running++
                            if (running in MILESTONES) {
                                events += StreakMilestoneEvent(habit = habit, epochDay = day, milestoneDays = running)
                            }
                        }
                    }
                    DayScheduleState.SCHEDULED -> {
                        if (fulfilled) {
                            running++
                            if (running in MILESTONES) {
                                events += StreakMilestoneEvent(habit = habit, epochDay = day, milestoneDays = running)
                            }
                        } else if (day < todayEpoch) {
                            running = 0
                        }
                    }
                }
            }
        }
        return events
    }
}
