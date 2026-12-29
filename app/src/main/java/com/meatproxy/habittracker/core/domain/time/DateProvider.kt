package com.meatproxy.habittracker.core.domain.time

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

interface DateProvider {
    fun today(): LocalDate
    fun nowEpochMs(): Long
    fun zoneId(): ZoneId
    fun rolloverHour(): Int = LogicalDay.MIN_ROLLOVER_HOUR

    fun dayOf(epochMs: Long): LocalDate =
        LogicalDay.dayOf(epochMs, zoneId(), rolloverHour())

    fun nextRolloverMs(bufferSeconds: Int = 5): Long =
        LogicalDay.nextRolloverMs(
            now = Instant.ofEpochMilli(nowEpochMs()).atZone(zoneId()),
            rolloverHour = rolloverHour(),
            bufferSeconds = bufferSeconds,
        )
}

class SystemDateProvider(
    private val clock: Clock = Clock.systemDefaultZone(),
    private val rolloverHourProvider: () -> Int = { LogicalDay.MIN_ROLLOVER_HOUR },
) : DateProvider {
    override fun rolloverHour(): Int = LogicalDay.clampRolloverHour(rolloverHourProvider())

    override fun today(): LocalDate = LogicalDay.today(ZonedDateTime.now(clock), rolloverHour())

    override fun nowEpochMs(): Long = clock.millis()

    override fun zoneId(): ZoneId = clock.zone
}
