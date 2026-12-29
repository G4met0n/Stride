package com.meatproxy.habittracker.core.domain.time

import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId

interface DateProvider {
    fun today(): LocalDate
    fun nowEpochMs(): Long
    fun zoneId(): ZoneId
}

class SystemDateProvider(
    private val clock: Clock = Clock.systemDefaultZone(),
) : DateProvider {
    override fun today(): LocalDate = LocalDate.now(clock)
    override fun nowEpochMs(): Long = clock.millis()
    override fun zoneId(): ZoneId = clock.zone
}
