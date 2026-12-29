package com.meatproxy.habittracker.features.widgets.domain

import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * Pure-Kotlin calculator for the next local midnight refresh timestamp (00:00:05 local time),
 * resilient to DST spring-forward / fall-back and timezone changes.
 */
object WidgetMidnightCalculator {
    fun nextMidnightEpochMs(now: ZonedDateTime): Long {
        val tomorrow = now.toLocalDate().plusDays(1)
        return ZonedDateTime.of(tomorrow, LocalTime.of(0, 0, 5), now.zone)
            .toInstant()
            .toEpochMilli()
    }
}
