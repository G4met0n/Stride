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
                    syncChecklistWithCompletion = true,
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
        assertThat(decoded.habits.first().syncChecklistWithCompletion).isTrue()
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

    @Test
    fun `decodeAndValidate decodes legacy v2 JSON without v3 fields and round-trips v3 tasks and projects`() {
        val legacyV2Json = """
            {
              "schemaVersion": 2,
              "exportedAtEpochMs": 1770000000000,
              "habits": [
                { "id": "h1", "name": "Read", "startEpochDay": 20500 }
              ]
            }
        """.trimIndent()

        val legacyDecoded = BackupSerializer.decodeAndValidate(legacyV2Json).getOrThrow()
        assertThat(legacyDecoded.habits).hasSize(1)
        assertThat(legacyDecoded.projects).isEmpty()
        assertThat(legacyDecoded.tasks).isEmpty()

        val v3Payload = StrideBackupPayload(
            schemaVersion = StrideBackupPayload.CURRENT_SCHEMA_VERSION,
            exportedAtEpochMs = 1_770_000_000_000L,
            projects = listOf(BackupProject(id = "p1", name = "Work", colorKey = "indigo")),
            tasks = listOf(
                BackupTask(
                    id = "t1",
                    title = "Ship Slice 2",
                    projectId = "p1",
                    priority = 1,
                    dueEpochDay = 20_500L,
                ),
            ),
            entityTags = listOf(BackupEntityTag("TASK", "t1", "tag1")),
        )
        val roundTripped = BackupSerializer.decodeAndValidate(BackupSerializer.encode(v3Payload)).getOrThrow()
        assertThat(roundTripped.projects).hasSize(1)
        assertThat(roundTripped.tasks).hasSize(1)
        assertThat(roundTripped.tasks.first().priority).isEqualTo(1)
        assertThat(roundTripped.entityTags).hasSize(1)
    }
}
