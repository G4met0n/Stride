package com.meatproxy.habittracker.core.domain.engine

import com.google.common.truth.Truth.assertThat
import com.meatproxy.habittracker.core.domain.model.CompletionStatus
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitCompletion
import com.meatproxy.habittracker.core.domain.model.HabitType
import com.meatproxy.habittracker.core.domain.model.ScheduleType
import com.meatproxy.habittracker.core.domain.time.SystemDateProvider
import org.junit.Test
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class StreakEngineTest {

    private fun done(habitId: String, date: LocalDate, value: Double = 1.0) = HabitCompletion(
        id = "$habitId-${date.toEpochDay()}",
        habitId = habitId,
        epochDay = date.toEpochDay(),
        value = value,
        status = CompletionStatus.COMPLETED,
    )

    private fun skip(habitId: String, date: LocalDate) = HabitCompletion(
        id = "$habitId-${date.toEpochDay()}",
        habitId = habitId,
        epochDay = date.toEpochDay(),
        value = 0.0,
        status = CompletionStatus.SKIPPED_FREE_DAY,
    )

    private fun relapse(habitId: String, date: LocalDate) = HabitCompletion(
        id = "$habitId-${date.toEpochDay()}",
        habitId = habitId,
        epochDay = date.toEpochDay(),
        value = 0.0,
        status = CompletionStatus.RELAPSE,
    )

    @Test
    fun `daily habit keeps current streak alive during today grace period`() {
        val start = LocalDate.of(2026, 3, 1)
        val today = LocalDate.of(2026, 3, 5)
        val habit = Habit(id = "h1", name = "Meditate", startEpochDay = start.toEpochDay())

        val logs = (0L..3L).map { done("h1", start.plusDays(it)) } // Mar 1..4 done, Mar 5 not yet
        val summary = StreakEngine.calculate(habit, logs, today)

        assertThat(summary.currentStreak).isEqualTo(4)
        assertThat(summary.bestStreak).isEqualTo(4)
        assertThat(summary.isCompletedToday).isFalse()
        assertThat(summary.consistencyPercent).isWithin(0.01).of(100.0)
    }

    @Test
    fun `unscheduled weekdays stay neutral while legacy manual skips break streaks strictly`() {
        val mon = LocalDate.of(2026, 3, 2) // Mon
        val habit = Habit(
            id = "h2",
            name = "Lift",
            scheduleType = ScheduleType.SPECIFIC_WEEKDAYS,
            scheduleDaysMask = Habit.maskFromDays(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)),
            startEpochDay = mon.toEpochDay(),
        )

        // Mon done, Tue off-weekday (neutral), Wed done, Thu off-weekday (neutral), Fri done -> streak 3
        val cleanLogs = listOf(
            done("h2", mon),
            done("h2", mon.plusDays(2)),
            done("h2", mon.plusDays(4)),
        )
        val cleanSummary = StreakEngine.calculate(habit, cleanLogs, mon.plusDays(4))
        assertThat(cleanSummary.currentStreak).isEqualTo(3)
        assertThat(cleanSummary.bestStreak).isEqualTo(3)
        assertThat(cleanSummary.totalCompletions).isEqualTo(3)

        // Legacy SKIPPED_FREE_DAY on scheduled Wednesday is treated as uncompleted -> resets streak to 0, then Fri = 1
        val legacySkipLogs = listOf(
            done("h2", mon),
            skip("h2", mon.plusDays(2)),
            done("h2", mon.plusDays(4)),
        )
        val strictSummary = StreakEngine.calculate(habit, legacySkipLogs, mon.plusDays(4))
        assertThat(strictSummary.currentStreak).isEqualTo(1)
        assertThat(strictSummary.bestStreak).isEqualTo(1)
        assertThat(strictSummary.totalCompletions).isEqualTo(2)
    }

    @Test
    fun `quit habit accumulates clean days automatically and resets on relapse without losing best streak`() {
        val start = LocalDate.of(2026, 1, 1)
        val today = LocalDate.of(2026, 1, 15) // 15 days total
        val habit = Habit(
            id = "q1",
            name = "No Sugar",
            type = HabitType.QUIT,
            startEpochDay = start.toEpochDay(),
        )

        // Relapse on Jan 11 (after 10 clean days: Jan 1..10). Clean Jan 12..15 = 4 days.
        val logs = listOf(relapse("q1", LocalDate.of(2026, 1, 11)))
        val summary = StreakEngine.calculate(habit, logs, today)

        assertThat(summary.bestStreak).isEqualTo(10)
        assertThat(summary.currentStreak).isEqualTo(4)
        assertThat(summary.totalCompletions).isEqualTo(14)
        assertThat(summary.isCompletedToday).isTrue()
    }

    @Test
    fun `times per week respects custom firstDayOfWeek boundary`() {
        // 2026-03-08 is Sunday, 2026-03-09 is Monday
        val start = LocalDate.of(2026, 3, 2) // Mon
        val habit = Habit(
            id = "w1",
            name = "Cardio",
            scheduleType = ScheduleType.TIMES_PER_WEEK,
            scheduleTargetCount = 2,
            startEpochDay = start.toEpochDay(),
        )

        // Done Mon Mar 2, Sun Mar 8, Tue Mar 10
        val logs = listOf(
            done("w1", LocalDate.of(2026, 3, 2)),
            done("w1", LocalDate.of(2026, 3, 8)),
            done("w1", LocalDate.of(2026, 3, 10)),
        )
        val today = LocalDate.of(2026, 3, 11) // Wed

        // With Monday start: Week 1 (Mar 2..8) has 2 completions (MET!), Week 2 (Mar 9..15) has 1 (in progress) -> streak 1
        val monSummary = StreakEngine.calculate(habit, logs, today, DayOfWeek.MONDAY)
        assertThat(monSummary.currentStreak).isEqualTo(1)

        // With Sunday start: Week 1 (Mar 1..7) has only 1 (MISSED), Week 2 (Mar 8..14) has 2 (Mar 8 + Mar 10 -> MET!) -> streak 1
        val sunSummary = StreakEngine.calculate(habit, logs, today, DayOfWeek.SUNDAY)
        assertThat(sunSummary.currentStreak).isEqualTo(1)
        assertThat(sunSummary.consistencyPercent).isWithin(0.01).of(50.0) // 1 of 2 weeks met
    }

    @Test
    fun `times per month handles leap year February accurately`() {
        val start = LocalDate.of(2024, 1, 1) // 2024 is a leap year
        val today = LocalDate.of(2024, 2, 29)
        val habit = Habit(
            id = "m1",
            name = "Deep Clean",
            scheduleType = ScheduleType.TIMES_PER_MONTH,
            scheduleTargetCount = 2,
            startEpochDay = start.toEpochDay(),
        )

        val logs = listOf(
            done("m1", LocalDate.of(2024, 1, 5)),
            done("m1", LocalDate.of(2024, 1, 20)),
            done("m1", LocalDate.of(2024, 2, 10)),
            done("m1", LocalDate.of(2024, 2, 29)), // Leap day!
        )

        val summary = StreakEngine.calculate(habit, logs, today)
        assertThat(summary.currentStreak).isEqualTo(2)
        assertThat(summary.bestStreak).isEqualTo(2)
        assertThat(summary.totalCompletions).isEqualTo(4)
    }

    @Test
    fun `DST spring forward and fall back transitions never break or duplicate streak days`() {
        // America/New_York springs forward on 2026-03-08 (23-hour day) and falls back on 2026-11-01 (25-hour day)
        val nyZone = ZoneId.of("America/New_York")
        val beforeSpringForward = ZonedDateTime.of(2026, 3, 7, 23, 30, 0, 0, nyZone)
        val onSpringForward = ZonedDateTime.of(2026, 3, 8, 23, 30, 0, 0, nyZone)
        val afterSpringForward = ZonedDateTime.of(2026, 3, 9, 23, 30, 0, 0, nyZone)

        val d1 = SystemDateProvider(Clock.fixed(beforeSpringForward.toInstant(), nyZone)).today()
        val d2 = SystemDateProvider(Clock.fixed(onSpringForward.toInstant(), nyZone)).today()
        val d3 = SystemDateProvider(Clock.fixed(afterSpringForward.toInstant(), nyZone)).today()

        assertThat(d2.toEpochDay() - d1.toEpochDay()).isEqualTo(1L)
        assertThat(d3.toEpochDay() - d2.toEpochDay()).isEqualTo(1L)

        val habit = Habit(id = "dst1", name = "Journal", startEpochDay = d1.toEpochDay())
        val logs = listOf(done("dst1", d1), done("dst1", d2), done("dst1", d3))
        val summary = StreakEngine.calculate(habit, logs, d3)
        assertThat(summary.currentStreak).isEqualTo(3)

        // Fall back in Europe/Prague (2026-10-25, 25-hour day)
        val pragueZone = ZoneId.of("Europe/Prague")
        val fb1 = SystemDateProvider(Clock.fixed(ZonedDateTime.of(2026, 10, 24, 22, 0, 0, 0, pragueZone).toInstant(), pragueZone)).today()
        val fb2 = SystemDateProvider(Clock.fixed(ZonedDateTime.of(2026, 10, 25, 22, 0, 0, 0, pragueZone).toInstant(), pragueZone)).today()
        val fb3 = SystemDateProvider(Clock.fixed(ZonedDateTime.of(2026, 10, 26, 22, 0, 0, 0, pragueZone).toInstant(), pragueZone)).today()

        val habit2 = Habit(id = "dst2", name = "Walk", startEpochDay = fb1.toEpochDay())
        val summary2 = StreakEngine.calculate(habit2, listOf(done("dst2", fb1), done("dst2", fb2), done("dst2", fb3)), fb3)
        assertThat(summary2.currentStreak).isEqualTo(3)
    }

    @Test
    fun `reconcileStartEpochDay restores start date after deleting backfilled past completions`() {
        val dec1 = LocalDate.of(2026, 12, 1).toEpochDay()
        val dec26 = LocalDate.of(2026, 12, 26).toEpochDay()
        val dec29 = LocalDate.of(2026, 12, 29).toEpochDay()

        // Habit created Dec 29, backfilled Dec 1 (start became Dec 1), then Dec 1 deleted -> snaps back to Dec 29
        assertThat(
            StreakEngine.reconcileStartEpochDay(
                currentStartEpochDay = dec1,
                createdEpochDay = dec29,
                earliestCompletionEpochDay = dec29,
            ),
        ).isEqualTo(dec29)

        // All completions deleted -> snaps back to createdEpochDay (Dec 29)
        assertThat(
            StreakEngine.reconcileStartEpochDay(
                currentStartEpochDay = dec1,
                createdEpochDay = dec29,
                earliestCompletionEpochDay = null,
            ),
        ).isEqualTo(dec29)

        // Backfilled Dec 1 and Dec 26, deleted Dec 1 -> snaps forward to Dec 26 (not past earliest remaining log)
        assertThat(
            StreakEngine.reconcileStartEpochDay(
                currentStartEpochDay = dec1,
                createdEpochDay = dec29,
                earliestCompletionEpochDay = dec26,
            ),
        ).isEqualTo(dec26)

        // Habit actually created Dec 1, deleted Dec 1 log -> stays Dec 1 (never erases real missed days after creation)
        assertThat(
            StreakEngine.reconcileStartEpochDay(
                currentStartEpochDay = dec1,
                createdEpochDay = dec1,
                earliestCompletionEpochDay = dec26,
            ),
        ).isEqualTo(dec1)

        // Legacy habit with unknown creation day (null) stays untouched
        assertThat(
            StreakEngine.reconcileStartEpochDay(
                currentStartEpochDay = dec1,
                createdEpochDay = null,
                earliestCompletionEpochDay = dec26,
            ),
        ).isEqualTo(dec1)
    }

    @Test
    fun `partial first week caps required completions to available days in that week`() {
        // 2026-03-07 is Saturday; week (Mon..Sun) only has 2 days left (Sat + Sun)
        val sat = LocalDate.of(2026, 3, 7)
        val sun = LocalDate.of(2026, 3, 8)
        val nextWed = LocalDate.of(2026, 3, 11)
        val habit = Habit(
            id = "w-partial",
            name = "Workout",
            scheduleType = ScheduleType.TIMES_PER_WEEK,
            scheduleTargetCount = 5,
            startEpochDay = sat.toEpochDay(),
        )

        val logs = listOf(done("w-partial", sat), done("w-partial", sun))
        val summary = StreakEngine.calculate(habit, logs, nextWed, DayOfWeek.MONDAY)
        // First partial week had only 2 available days and both were completed -> met (100% consistency, streak 1)
        assertThat(summary.currentStreak).isEqualTo(1)
        assertThat(summary.consistencyPercent).isWithin(0.01).of(100.0)
    }
}
