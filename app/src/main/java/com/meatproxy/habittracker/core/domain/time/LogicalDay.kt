package com.meatproxy.habittracker.core.domain.time

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Single source of truth for logical calendar days respecting the user's custom day-rollover hour.
 *
 * For example, with `rolloverHour = 4`, wall-clock times between `00:00` and `03:59` still belong
 * to the previous calendar date; the new logical day begins at `04:00` local time.
 *
 * Uses wall-clock [LocalTime] comparison so DST spring-forward and fall-back transitions never
 * shift the rollover boundary by an extra hour.
 */
object LogicalDay {
    const val MIN_ROLLOVER_HOUR: Int = 0
    const val MAX_ROLLOVER_HOUR: Int = 6

    fun clampRolloverHour(hour: Int): Int = hour.coerceIn(MIN_ROLLOVER_HOUR, MAX_ROLLOVER_HOUR)

    fun today(now: ZonedDateTime, rolloverHour: Int): LocalDate {
        val h = clampRolloverHour(rolloverHour)
        val localDate = now.toLocalDate()
        return if (now.toLocalTime().hour < h) localDate.minusDays(1) else localDate
    }

    fun dayOf(epochMs: Long, zoneId: ZoneId, rolloverHour: Int): LocalDate =
        today(Instant.ofEpochMilli(epochMs).atZone(zoneId), rolloverHour)

    fun startOfDayMs(date: LocalDate, zoneId: ZoneId, rolloverHour: Int): Long {
        val h = clampRolloverHour(rolloverHour)
        return ZonedDateTime.of(date, LocalTime.of(h, 0), zoneId)
            .toInstant()
            .toEpochMilli()
    }

    fun endOfDayMs(date: LocalDate, zoneId: ZoneId, rolloverHour: Int): Long =
        startOfDayMs(date.plusDays(1), zoneId, rolloverHour) - 1L

    /**
     * Returns the epoch milliseconds of the next logical-day rollover strictly after [now],
     * offset by [bufferSeconds] (default 5s) so scheduled alarms fire safely inside the new day.
     */
    fun nextRolloverMs(
        now: ZonedDateTime,
        rolloverHour: Int,
        bufferSeconds: Int = 5,
    ): Long {
        val h = clampRolloverHour(rolloverHour)
        val sec = bufferSeconds.coerceIn(0, 59)
        val nextLogicalDay = today(now, h).plusDays(1)
        val candidate = ZonedDateTime.of(nextLogicalDay, LocalTime.of(h, 0, sec), now.zone)
        return if (candidate.isAfter(now)) {
            candidate.toInstant().toEpochMilli()
        } else {
            ZonedDateTime.of(nextLogicalDay.plusDays(1), LocalTime.of(h, 0, sec), now.zone)
                .toInstant()
                .toEpochMilli()
        }
    }
}
