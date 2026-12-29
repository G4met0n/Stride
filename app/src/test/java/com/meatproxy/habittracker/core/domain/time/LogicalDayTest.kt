package com.meatproxy.habittracker.core.domain.time

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class LogicalDayTest {

    @Test
    fun `rolloverHour 0 behaves as standard midnight`() {
        val zone = ZoneId.of("Europe/Prague")
        val beforeMidnight = ZonedDateTime.of(2026, 5, 10, 23, 59, 59, 0, zone)
        val atMidnight = ZonedDateTime.of(2026, 5, 11, 0, 0, 0, 0, zone)

        assertThat(LogicalDay.today(beforeMidnight, 0)).isEqualTo(LocalDate.of(2026, 5, 10))
        assertThat(LogicalDay.today(atMidnight, 0)).isEqualTo(LocalDate.of(2026, 5, 11))
    }

    @Test
    fun `rolloverHour 4 keeps 00_00 through 03_59 on previous logical day`() {
        val zone = ZoneId.of("Europe/Prague")
        val oneAm = ZonedDateTime.of(2026, 5, 11, 1, 30, 0, 0, zone)
        val threeFiftyNine = ZonedDateTime.of(2026, 5, 11, 3, 59, 59, 0, zone)
        val fourAm = ZonedDateTime.of(2026, 5, 11, 4, 0, 0, 0, zone)

        assertThat(LogicalDay.today(oneAm, 4)).isEqualTo(LocalDate.of(2026, 5, 10))
        assertThat(LogicalDay.today(threeFiftyNine, 4)).isEqualTo(LocalDate.of(2026, 5, 10))
        assertThat(LogicalDay.today(fourAm, 4)).isEqualTo(LocalDate.of(2026, 5, 11))
    }

    @Test
    fun `rolloverHour is clamped to 0 through 6`() {
        val zone = ZoneId.of("UTC")
        val fiveAm = ZonedDateTime.of(2026, 5, 11, 5, 0, 0, 0, zone)
        val sixAm = ZonedDateTime.of(2026, 5, 11, 6, 0, 0, 0, zone)

        assertThat(LogicalDay.today(fiveAm, -3)).isEqualTo(LocalDate.of(2026, 5, 11))
        assertThat(LogicalDay.today(fiveAm, 12)).isEqualTo(LocalDate.of(2026, 5, 10))
        assertThat(LogicalDay.today(sixAm, 12)).isEqualTo(LocalDate.of(2026, 5, 11))
    }

    @Test
    fun `DST spring forward and fall back keep wall-clock rollover accurate`() {
        // America/New_York springs forward on 2026-03-08 (02:00 -> 03:00)
        val ny = ZoneId.of("America/New_York")
        val springBeforeRollover = ZonedDateTime.of(2026, 3, 8, 3, 30, 0, 0, ny)
        val springAtRollover = ZonedDateTime.of(2026, 3, 8, 4, 0, 0, 0, ny)

        assertThat(LogicalDay.today(springBeforeRollover, 4)).isEqualTo(LocalDate.of(2026, 3, 7))
        assertThat(LogicalDay.today(springAtRollover, 4)).isEqualTo(LocalDate.of(2026, 3, 8))

        // America/New_York falls back on 2026-11-01 (01:00..01:59 repeats)
        val fallBeforeRollover = ZonedDateTime.of(2026, 11, 1, 1, 30, 0, 0, ny)
        val fallAtRollover = ZonedDateTime.of(2026, 11, 1, 4, 0, 0, 0, ny)

        assertThat(LogicalDay.today(fallBeforeRollover, 4)).isEqualTo(LocalDate.of(2026, 10, 31))
        assertThat(LogicalDay.today(fallAtRollover, 4)).isEqualTo(LocalDate.of(2026, 11, 1))
    }

    @Test
    fun `nextRolloverMs targets same morning when before rollover and next morning when after`() {
        val zone = ZoneId.of("Europe/Prague")

        // At 01:30 with rollover 4 -> next rollover is SAME calendar morning at 04:00:05
        val oneThirty = ZonedDateTime.of(2026, 5, 11, 1, 30, 0, 0, zone)
        val nextFromEarly = Instant.ofEpochMilli(LogicalDay.nextRolloverMs(oneThirty, 4)).atZone(zone)
        assertThat(nextFromEarly.toLocalDate()).isEqualTo(LocalDate.of(2026, 5, 11))
        assertThat(nextFromEarly.hour).isEqualTo(4)
        assertThat(nextFromEarly.second).isEqualTo(5)

        // At 10:00 with rollover 4 -> next rollover is NEXT calendar morning at 04:00:05
        val tenAm = ZonedDateTime.of(2026, 5, 11, 10, 0, 0, 0, zone)
        val nextFromLate = Instant.ofEpochMilli(LogicalDay.nextRolloverMs(tenAm, 4)).atZone(zone)
        assertThat(nextFromLate.toLocalDate()).isEqualTo(LocalDate.of(2026, 5, 12))
        assertThat(nextFromLate.hour).isEqualTo(4)
        assertThat(nextFromLate.second).isEqualTo(5)
    }

    @Test
    fun `SystemDateProvider reflects dynamic rolloverHour changes immediately`() {
        val zone = ZoneId.of("UTC")
        val twoAm = ZonedDateTime.of(2026, 6, 15, 2, 0, 0, 0, zone)
        var rollover = 0
        val provider = SystemDateProvider(
            clock = Clock.fixed(twoAm.toInstant(), zone),
            rolloverHourProvider = { rollover },
        )

        assertThat(provider.today()).isEqualTo(LocalDate.of(2026, 6, 15))
        rollover = 4
        assertThat(provider.today()).isEqualTo(LocalDate.of(2026, 6, 14))
        assertThat(provider.dayOf(twoAm.toInstant().toEpochMilli())).isEqualTo(LocalDate.of(2026, 6, 14))
    }

    @Test
    fun `production code contains no raw LocalDate_now or YearMonth_now calls`() {
        val srcRoot = File("src/main/java/com/meatproxy/habittracker")
        assertThat(srcRoot.exists()).isTrue()

        val violations = mutableListOf<String>()
        srcRoot.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { file ->
                file.readLines().forEachIndexed { idx, line ->
                    val trimmed = line.trim()
                    if (!trimmed.startsWith("//") && !trimmed.startsWith("*")) {
                        if (trimmed.contains("LocalDate.now(") || trimmed.contains("YearMonth.now(")) {
                            violations += "${file.relativeTo(srcRoot)}:${idx + 1}: $trimmed"
                        }
                    }
                }
            }

        assertThat(violations).isEmpty()
    }
}
