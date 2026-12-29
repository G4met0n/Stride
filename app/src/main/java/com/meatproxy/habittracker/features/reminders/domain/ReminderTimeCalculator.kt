package com.meatproxy.habittracker.features.reminders.domain

import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * Pure-Kotlin next-alarm time calculator that respects weekday bitmasks,
 * device timezones, and Daylight Saving Time (DST) transitions.
 */
object ReminderTimeCalculator {

    /**
     * Computes the next trigger timestamp (epoch millis) strictly after [now] for a reminder
     * firing at [minutesOfDay] on any weekday present in [daysMask] (Mon=1..Sun=64).
     * Returns null if [daysMask] has no days selected.
     */
    fun nextTriggerEpochMs(
        minutesOfDay: Int,
        daysMask: Int,
        now: ZonedDateTime,
    ): Long? {
        if ((daysMask and 0b1111111) == 0) return null
        val clamped = minutesOfDay.coerceIn(0, 23 * 60 + 59)
        val targetTime = LocalTime.of(clamped / 60, clamped % 60)

        for (dayOffset in 0L..7L) {
            val candidateDate = now.toLocalDate().plusDays(dayOffset)
            val dayBit = 1 shl (candidateDate.dayOfWeek.value - 1)
            if ((daysMask and dayBit) == 0) continue

            // ZonedDateTime.of handles DST spring-forward gaps & fall-back overlaps safely
            val candidate = ZonedDateTime.of(candidateDate, targetTime, now.zone)
            if (candidate.isAfter(now)) {
                return candidate.toInstant().toEpochMilli()
            }
        }
        return null
    }

    fun isDayEnabled(daysMask: Int, dayOfWeek: DayOfWeek): Boolean =
        (daysMask and (1 shl (dayOfWeek.value - 1))) != 0
}
