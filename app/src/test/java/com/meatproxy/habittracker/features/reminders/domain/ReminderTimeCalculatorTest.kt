package com.meatproxy.habittracker.features.reminders.domain

import com.google.common.truth.Truth.assertThat
import com.meatproxy.habittracker.core.domain.model.Habit
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderTimeCalculatorTest {

    @Test
    fun `nextTriggerEpochMs schedules later today or next matching weekday`() {
        val zone = ZoneId.of("Europe/Prague")
        // Monday 2026-03-02 at 09:00
        val now = ZonedDateTime.of(2026, 3, 2, 9, 0, 0, 0, zone)

        // Reminder at 18:00 on Mondays -> today at 18:00
        val monMask = Habit.maskFromDays(setOf(DayOfWeek.MONDAY))
        val todayTrigger = ReminderTimeCalculator.nextTriggerEpochMs(18 * 60, monMask, now)!!
        val todayZoned = Instant.ofEpochMilli(todayTrigger).atZone(zone)
        assertThat(todayZoned.toLocalDate()).isEqualTo(now.toLocalDate())
        assertThat(todayZoned.hour).isEqualTo(18)

        // Reminder at 08:00 on Mon & Wed -> skips today (past 08:00), picks Wednesday 08:00
        val monWedMask = Habit.maskFromDays(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY))
        val nextTrigger = ReminderTimeCalculator.nextTriggerEpochMs(8 * 60, monWedMask, now)!!
        val nextZoned = Instant.ofEpochMilli(nextTrigger).atZone(zone)
        assertThat(nextZoned.dayOfWeek).isEqualTo(DayOfWeek.WEDNESDAY)
        assertThat(nextZoned.hour).isEqualTo(8)
    }

    @Test
    fun `nextTriggerEpochMs handles DST spring forward without crashing or returning past time`() {
        // America/New_York springs forward on 2026-03-08 at 02:00 -> 03:00
        val ny = ZoneId.of("America/New_York")
        val beforeGap = ZonedDateTime.of(2026, 3, 8, 1, 30, 0, 0, ny)

        val triggerMs = ReminderTimeCalculator.nextTriggerEpochMs(
            minutesOfDay = 2 * 60 + 30, // 02:30 (in the DST gap!)
            daysMask = Habit.ALL_DAYS_MASK,
            now = beforeGap,
        )!!
        assertThat(triggerMs).isGreaterThan(beforeGap.toInstant().toEpochMilli())
    }

    @Test
    fun `nextTriggerEpochMs returns null when no weekdays are enabled`() {
        val now = ZonedDateTime.of(2026, 3, 2, 9, 0, 0, 0, ZoneId.of("UTC"))
        assertThat(ReminderTimeCalculator.nextTriggerEpochMs(8 * 60, 0, now)).isNull()
    }
}
