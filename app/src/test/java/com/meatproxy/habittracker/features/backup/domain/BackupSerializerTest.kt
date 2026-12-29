package com.meatproxy.habittracker.features.backup.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class BackupSerializerTest {

    @Test
    fun `encode and decodeAndValidate round-trips full payload including Ideal-Range stops`() {
        val payload = StrideBackupPayload(
            schemaVersion = StrideBackupPayload.CURRENT_SCHEMA_VERSION,
            exportedAtEpochMs = 1_770_000_000_000L,
            habits = listOf(
                BackupHabit(
                    id = "h1",
                    name = "Sleep",
                    type = "MEASURABLE",
                    targetValue = 8.0,
                    unit = "h",
                    targetMode = "IDEAL_RANGE",
                    idealTolerance = 0.5,
                    colorPhaseMode = "CUSTOM_STOPS",
                    customColorStopsJson = """[{"maxValue":6.0,"colorHex":4293870660,"label":"<6h"}]""",
                    startEpochDay = 20_500L,
                ),
            ),
            completions = listOf(
                BackupCompletion("c1", "h1", 20_500L, 8.0, "COMPLETED", 1_770_000_000_000L),
            ),
            reminders = listOf(
                BackupReminder("r1", "h1", 22 * 60, 0b1111111, true, "Wind down for sleep"),
            ),
        )

        val encoded = BackupSerializer.encode(payload)
        val decoded = BackupSerializer.decodeAndValidate(encoded).getOrThrow()

        assertThat(decoded.habits).hasSize(1)
        assertThat(decoded.habits.first().targetMode).isEqualTo("IDEAL_RANGE")
        assertThat(decoded.completions).hasSize(1)
        assertThat(decoded.reminders).hasSize(1)
    }

    @Test
    fun `decodeAndValidate rejects corrupted JSON, future schema versions, and orphan completions`() {
        assertThat(BackupSerializer.decodeAndValidate("").isFailure).isTrue()
        assertThat(BackupSerializer.decodeAndValidate("{not valid json").isFailure).isTrue()

        val futureSchema = BackupSerializer.encode(
            StrideBackupPayload(schemaVersion = 999, exportedAtEpochMs = 0L),
        )
        assertThat(BackupSerializer.decodeAndValidate(futureSchema).isFailure).isTrue()

        val orphanCompletion = BackupSerializer.encode(
            StrideBackupPayload(
                schemaVersion = 2,
                exportedAtEpochMs = 0L,
                habits = emptyList(),
                completions = listOf(BackupCompletion("c1", "missing_habit", 20_500L, 1.0, "COMPLETED")),
            ),
        )
        assertThat(BackupSerializer.decodeAndValidate(orphanCompletion).isFailure).isTrue()
    }
}
