package com.meatproxy.habittracker.features.analytics.domain

import com.google.common.truth.Truth.assertThat
import com.meatproxy.habittracker.core.domain.model.Category
import com.meatproxy.habittracker.core.domain.model.CompletionStatus
import com.meatproxy.habittracker.core.domain.model.EntityOwnerType
import com.meatproxy.habittracker.core.domain.model.FocusMode
import com.meatproxy.habittracker.core.domain.model.FocusSession
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitCompletion
import com.meatproxy.habittracker.core.domain.model.Project
import com.meatproxy.habittracker.core.domain.model.TaskItem
import com.meatproxy.habittracker.core.domain.model.TaskStatus
import com.meatproxy.habittracker.features.backup.domain.BackupCompletion
import com.meatproxy.habittracker.features.backup.domain.BackupFocusSession
import com.meatproxy.habittracker.features.backup.domain.BackupHabit
import com.meatproxy.habittracker.features.backup.domain.BackupProject
import com.meatproxy.habittracker.features.backup.domain.BackupTask
import com.meatproxy.habittracker.features.backup.domain.OpenDataExporter
import com.meatproxy.habittracker.features.backup.domain.StrideBackupPayload
import com.meatproxy.habittracker.features.security.PinHasher
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class MilestoneDTests {

    @Test
    fun `combined activity heatmap, timeOfDayDistribution, and focus hours by project and tag compute cleanly`() {
        val zone = ZoneId.of("UTC")
        val today = LocalDate.of(2026, 6, 10)
        val ts9am = ZonedDateTime.of(2026, 6, 10, 9, 15, 0, 0, zone).toInstant().toEpochMilli()
        val ts21pm = ZonedDateTime.of(2026, 6, 10, 21, 30, 0, 0, zone).toInstant().toEpochMilli()

        val habit = Habit(id = "h1", name = "Code", startEpochDay = today.minusDays(5).toEpochDay())
        val comp = HabitCompletion("c1", "h1", today.toEpochDay(), 1.0, CompletionStatus.COMPLETED, updatedAtEpochMs = ts9am)
        val task = TaskItem(
            id = "t1",
            title = "Review PR",
            projectId = "p1",
            status = TaskStatus.DONE,
            completedAtEpochMs = ts21pm,
            completedEpochDay = today.toEpochDay(),
        )
        val session = FocusSession(
            id = "f1",
            ownerType = EntityOwnerType.TASK,
            ownerId = "t1",
            projectId = "p1",
            mode = FocusMode.POMODORO,
            startedAtEpochMs = ts9am,
            endedAtEpochMs = ts9am + 1_800_000L,
            plannedSeconds = 1800,
            elapsedSeconds = 1800,
            logicalEpochDay = today.toEpochDay(),
        )
        val proj = Project(id = "p1", name = "Engineering")
        val tag = Category(id = "tag1", name = "DeepWork")

        val weeks = AnalyticsCalculator.buildCombinedActivityHeatmap(
            habits = listOf(habit),
            completions = listOf(comp),
            tasks = listOf(task),
            focusSessions = listOf(session),
            today = today,
            weekCount = 5,
        )
        assertThat(weeks).hasSize(5)
        val todayCell = weeks.flatten().first { it.isToday }
        assertThat(todayCell.ratio).isWithin(0.01f).of(1.0f)

        val hourly = AnalyticsCalculator.timeOfDayDistribution(listOf(comp), listOf(task), zone)
        assertThat(hourly).hasSize(24)
        assertThat(hourly[9]).isEqualTo(1)
        assertThat(hourly[21]).isEqualTo(1)

        val byProj = AnalyticsCalculator.focusHoursByProject(listOf(session), listOf(proj))
        assertThat(byProj).hasSize(1)
        assertThat(byProj.first().first).isEqualTo("Engineering")
        assertThat(byProj.first().second).isWithin(0.001).of(0.5)

        val byTag = AnalyticsCalculator.focusHoursByTag(
            sessions = listOf(session),
            tags = listOf(tag),
            habitTagMap = emptyMap(),
            taskTagMap = mapOf("t1" to setOf("tag1")),
        )
        assertThat(byTag.first().first).isEqualTo("DeepWork")
        assertThat(byTag.first().second).isWithin(0.001).of(0.5)
    }

    @Test
    fun `PinHasher salts and verifies PINs securely`() {
        val salt1 = PinHasher.generateSalt()
        val salt2 = PinHasher.generateSalt()
        assertThat(salt1).isNotEqualTo(salt2)

        val hash = PinHasher.hashPin("2580", salt1)
        assertThat(PinHasher.verify("2580", salt1, hash)).isTrue()
        assertThat(PinHasher.verify("0000", salt1, hash)).isFalse()
        assertThat(PinHasher.verify("2580", salt2, hash)).isFalse()
    }

    @Test
    fun `OpenDataExporter outputs valid CSV and Markdown including habits, tasks, and focus sessions`() {
        val day = LocalDate.of(2026, 6, 10).toEpochDay()
        val payload = StrideBackupPayload(
            exportedAtEpochMs = 1_770_000_000_000L,
            habits = listOf(BackupHabit(id = "h1", name = "Read, Daily", startEpochDay = day)),
            completions = listOf(BackupCompletion("c1", "h1", day, 1.0, "COMPLETED")),
            projects = listOf(BackupProject(id = "p1", name = "Personal")),
            tasks = listOf(BackupTask(id = "t1", title = "File taxes", projectId = "p1", priority = 1, dueEpochDay = day, status = "DONE")),
            focusSessions = listOf(BackupFocusSession("f1", "TASK", "t1", "p1", "POMODORO", 0L, 1500_000L, 1500, 1500, day)),
        )

        val csv = OpenDataExporter.toCsv(payload)
        assertThat(csv).contains("record_type,date,name_or_title")
        assertThat(csv).contains("\"Read, Daily\"")
        assertThat(csv).contains("File taxes")
        assertThat(csv).contains("FOCUS_SESSION")

        val md = OpenDataExporter.toMarkdown(payload)
        assertThat(md).contains("# Stride Export")
        assertThat(md).contains("- [x] **File taxes**")
        assertThat(md).contains("Focus Sessions")
    }
}
