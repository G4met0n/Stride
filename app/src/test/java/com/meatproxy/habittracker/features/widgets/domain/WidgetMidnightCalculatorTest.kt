package com.meatproxy.habittracker.features.widgets.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class WidgetMidnightCalculatorTest {

    @Test
    fun `nextMidnightEpochMs targets 00_00_05 of the next local day`() {
        val zone = ZoneId.of("Europe/Prague")
        val now = ZonedDateTime.of(2026, 12, 29, 23, 50, 0, 0, zone)
        val nextMs = WidgetMidnightCalculator.nextMidnightEpochMs(now)
        val nextZoned = Instant.ofEpochMilli(nextMs).atZone(zone)

        assertThat(nextZoned.toLocalDate()).isEqualTo(now.toLocalDate().plusDays(1))
        assertThat(nextZoned.hour).isEqualTo(0)
        assertThat(nextZoned.minute).isEqualTo(0)
        assertThat(nextZoned.second).isEqualTo(5)
    }

    @Test
    fun `nextMidnightEpochMs stays accurate across DST transitions`() {
        val ny = ZoneId.of("America/New_York")
        val eveOfDst = ZonedDateTime.of(2026, 3, 7, 14, 0, 0, 0, ny)
        val nextMs = WidgetMidnightCalculator.nextMidnightEpochMs(eveOfDst)
        val nextZoned = Instant.ofEpochMilli(nextMs).atZone(ny)

        assertThat(nextZoned.toLocalDate()).isEqualTo(eveOfDst.toLocalDate().plusDays(1))
        assertThat(nextMs).isGreaterThan(eveOfDst.toInstant().toEpochMilli())
    }

    @Test
    fun `nextMidnightEpochMs respects custom day rollover hour`() {
        val zone = ZoneId.of("Europe/Prague")
        val twoAm = ZonedDateTime.of(2026, 12, 29, 2, 0, 0, 0, zone)
        val nextMs = WidgetMidnightCalculator.nextMidnightEpochMs(twoAm, rolloverHour = 4)
        val nextZoned = Instant.ofEpochMilli(nextMs).atZone(zone)

        assertThat(nextZoned.toLocalDate()).isEqualTo(twoAm.toLocalDate())
        assertThat(nextZoned.hour).isEqualTo(4)
        assertThat(nextZoned.minute).isEqualTo(0)
        assertThat(nextZoned.second).isEqualTo(5)
    }
}
