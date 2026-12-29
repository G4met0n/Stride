package com.meatproxy.habittracker.features.widgets.domain

import com.meatproxy.habittracker.core.domain.time.LogicalDay
import java.time.ZonedDateTime

/**
 * Pure-Kotlin calculator for the next logical-day rollover refresh timestamp
 * (rollover hour + 5s local time), resilient to DST spring-forward / fall-back and timezone changes.
 */
object WidgetMidnightCalculator {
    fun nextMidnightEpochMs(
        now: ZonedDateTime,
        rolloverHour: Int = LogicalDay.MIN_ROLLOVER_HOUR,
    ): Long = LogicalDay.nextRolloverMs(
        now = now,
        rolloverHour = rolloverHour,
        bufferSeconds = 5,
    )
}
