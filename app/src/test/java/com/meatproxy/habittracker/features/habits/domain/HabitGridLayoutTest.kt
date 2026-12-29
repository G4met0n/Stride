package com.meatproxy.habittracker.features.habits.domain

import com.google.common.truth.Truth.assertThat
import com.meatproxy.habittracker.core.domain.model.CompletionStatus
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitCompletion
import com.meatproxy.habittracker.core.domain.model.HabitType
import com.meatproxy.habittracker.core.domain.model.ScheduleType
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class HabitGridLayoutTest {

    @Test
    fun `buildHeatmapWeeks aligns today in rightmost column and respects firstDayOfWeek`() {
        val today = LocalDate.of(2026, 3, 11) // Wednesday
        val habit = Habit(
            id = "h1",
            name = "Read",
            startEpochDay = today.minusDays(100).toEpochDay(),
        )

        // Monday start -> Wednesday is row index 2 (Mon=0, Tue=1, Wed=2)
        val monWeeks = HabitGridLayout.buildHeatmapWeeks(habit, emptyMap(), today, DayOfWeek.MONDAY, weekCount = 52)
        assertThat(monWeeks).hasSize(52)
        assertThat(monWeeks.last()[2].isToday).isTrue()
        assertThat(monWeeks.last()[3].isFuture).isTrue()
        assertThat(monWeeks.last()[6].isFuture).isTrue()

        // Sunday start -> Wednesday is row index 3 (Sun=0, Mon=1, Tue=2, Wed=3)
        val sunWeeks = HabitGridLayout.buildHeatmapWeeks(habit, emptyMap(), today, DayOfWeek.SUNDAY, weekCount = 52)
        assertThat(sunWeeks.last()[3].isToday).isTrue()
        assertThat(sunWeeks.last()[4].isFuture).isTrue()
    }

    @Test
    fun `buildHeatmapWeeks marks free rest days and quit relapses accurately`() {
        val mon = LocalDate.of(2026, 3, 2)
        val wed = LocalDate.of(2026, 3, 4)
        val habit = Habit(
            id = "h2",
            name = "Gym",
            scheduleType = ScheduleType.SPECIFIC_WEEKDAYS,
            scheduleDaysMask = Habit.maskFromDays(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)),
            startEpochDay = mon.toEpochDay(),
        )

        val weeks = HabitGridLayout.buildHeatmapWeeks(habit, emptyMap(), wed, DayOfWeek.MONDAY, weekCount = 2)
        val currentWeek = weeks.last()
        assertThat(currentWeek[0].isFreeDay).isFalse() // Monday scheduled
        assertThat(currentWeek[1].isFreeDay).isTrue()  // Tuesday rest day
        assertThat(currentWeek[2].isToday).isTrue()    // Wednesday today

        val quitHabit = Habit(id = "q1", name = "No Sugar", type = HabitType.QUIT, startEpochDay = mon.toEpochDay())
        val relapseMap = mapOf(
            mon.plusDays(1).toEpochDay() to HabitCompletion("c1", "q1", mon.plusDays(1).toEpochDay(), 0.0, CompletionStatus.RELAPSE),
        )
        val quitWeeks = HabitGridLayout.buildHeatmapWeeks(quitHabit, relapseMap, wed, DayOfWeek.MONDAY, weekCount = 2)
        assertThat(quitWeeks.last()[0].ratio).isWithin(0.01f).of(1f)
        assertThat(quitWeeks.last()[1].isRelapse).isTrue()
        assertThat(quitWeeks.last()[2].ratio).isWithin(0.01f).of(1f)
    }

    @Test
    fun `buildMonthCalendar computes leading empty slots and leap February days accurately`() {
        // February 2024 starts on Thursday (4th day of week) and has 29 days
        val feb2024 = YearMonth.of(2024, 2)
        val today = LocalDate.of(2024, 2, 29)
        val habit = Habit(id = "h3", name = "Run", startEpochDay = LocalDate.of(2024, 2, 1).toEpochDay())

        // Monday start -> Mon(0), Tue(1), Wed(2) are 3 leading empty slots
        val cellsMon = HabitGridLayout.buildMonthCalendar(habit, emptyMap(), feb2024, today, DayOfWeek.MONDAY)
        assertThat(cellsMon.take(3).all { it.dayOfMonth == null }).isTrue()
        assertThat(cellsMon[3].dayOfMonth).isEqualTo(1)
        assertThat(cellsMon.last().dayOfMonth).isEqualTo(29)
        assertThat(cellsMon.last().isToday).isTrue()
        assertThat(cellsMon).hasSize(3 + 29)
    }

    @Test
    fun `buildMonthCalendar sets isFulfilled accurately for AT_MOST habits`() {
        val mar2026 = YearMonth.of(2026, 3)
        val start = LocalDate.of(2026, 3, 1)
        val today = LocalDate.of(2026, 3, 3)
        val habit = Habit(
            id = "limit1",
            name = "Coffee",
            type = HabitType.MEASURABLE,
            targetValue = 2.0,
            targetMode = com.meatproxy.habittracker.core.domain.model.TargetMode.AT_MOST,
            startEpochDay = start.toEpochDay(),
        )
        val completions = mapOf(
            // Mar 1: unlogged (0 <= 2) -> fulfilled
            // Mar 2: logged 1 <= 2 -> fulfilled (even though ratio < 1f)
            LocalDate.of(2026, 3, 2).toEpochDay() to HabitCompletion("c1", "limit1", LocalDate.of(2026, 3, 2).toEpochDay(), 1.0, CompletionStatus.COMPLETED),
            // Mar 3: logged 3 > 2 -> NOT fulfilled
            LocalDate.of(2026, 3, 3).toEpochDay() to HabitCompletion("c2", "limit1", LocalDate.of(2026, 3, 3).toEpochDay(), 3.0, CompletionStatus.PARTIAL),
        )
        val cells = HabitGridLayout.buildMonthCalendar(habit, completions, mar2026, today, DayOfWeek.MONDAY)
        val day1 = cells.first { it.dayOfMonth == 1 }
        val day2 = cells.first { it.dayOfMonth == 2 }
        val day3 = cells.first { it.dayOfMonth == 3 }

        assertThat(day1.isFulfilled).isTrue()
        assertThat(day2.isFulfilled).isTrue()
        assertThat(day3.isFulfilled).isFalse()
    }
}
