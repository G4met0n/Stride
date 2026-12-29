package com.meatproxy.habittracker.features.backup.domain

import java.time.LocalDate

/**
 * Pure-Kotlin open-format exporter generating standard CSV and Markdown reports
 * from a [StrideBackupPayload] (zero proprietary lock-in, 100% offline).
 */
object OpenDataExporter {

    fun toCsv(payload: StrideBackupPayload): String {
        val sb = StringBuilder()
        val habitNameById = payload.habits.associate { it.id to it.name }
        val projectNameById = payload.projects.associate { it.id to it.name }

        sb.appendLine("record_type,date,name_or_title,status_or_type,value_or_priority,unit_or_project,notes")

        for (c in payload.completions.sortedBy { it.epochDay }) {
            val hName = habitNameById[c.habitId] ?: c.habitId
            val date = LocalDate.ofEpochDay(c.epochDay).toString()
            sb.appendLine(
                listOf("HABIT_LOG", date, hName, c.status, c.value.toString(), "", "")
                    .joinToString(",") { csvEscape(it) },
            )
        }

        for (t in payload.tasks.sortedBy { it.dueEpochDay ?: Long.MAX_VALUE }) {
            val date = t.dueEpochDay?.let { LocalDate.ofEpochDay(it).toString() }.orEmpty()
            val proj = t.projectId?.let { projectNameById[it] }.orEmpty()
            sb.appendLine(
                listOf("TASK", date, t.title, t.status, "P${t.priority}", proj, t.notes)
                    .joinToString(",") { csvEscape(it) },
            )
        }

        for (s in payload.focusSessions.sortedBy { it.logicalEpochDay }) {
            val date = LocalDate.ofEpochDay(s.logicalEpochDay).toString()
            val proj = s.projectId?.let { projectNameById[it] }.orEmpty()
            val mins = "%.1f".format(s.elapsedSeconds / 60.0)
            sb.appendLine(
                listOf("FOCUS_SESSION", date, s.ownerId ?: "Focus", s.mode, mins, proj, "")
                    .joinToString(",") { csvEscape(it) },
            )
        }
        return sb.toString()
    }

    fun toMarkdown(payload: StrideBackupPayload): String {
        val sb = StringBuilder()
        val projectNameById = payload.projects.associate { it.id to it.name }
        val completionCountByHabit = payload.completions.groupBy { it.habitId }.mapValues { it.value.size }

        sb.appendLine("# Stride Export")
        sb.appendLine()
        sb.appendLine("- Habits: ${payload.habits.size}")
        sb.appendLine("- Habit Logs: ${payload.completions.size}")
        sb.appendLine("- Tasks: ${payload.tasks.size}")
        sb.appendLine("- Projects: ${payload.projects.size}")
        sb.appendLine("- Focus Sessions: ${payload.focusSessions.size}")
        sb.appendLine()

        sb.appendLine("## Habits")
        if (payload.habits.isEmpty()) {
            sb.appendLine("_None_")
        } else {
            for (h in payload.habits) {
                val archived = if (h.isArchived) " (Archived)" else ""
                val logs = completionCountByHabit[h.id] ?: 0
                sb.appendLine("- **${h.name}**$archived — ${h.type}, target `${h.targetValue} ${h.unit}`.trim() ($logs logs)")
            }
        }
        sb.appendLine()

        sb.appendLine("## Tasks")
        if (payload.tasks.isEmpty()) {
            sb.appendLine("_None_")
        } else {
            for (t in payload.tasks) {
                val box = if (t.status == "DONE") "[x]" else "[ ]"
                val due = t.dueEpochDay?.let { " · due ${LocalDate.ofEpochDay(it)}" }.orEmpty()
                val proj = t.projectId?.let { " · #${projectNameById[it] ?: it}" }.orEmpty()
                sb.appendLine("- $box **${t.title}** (P${t.priority}$due$proj)")
            }
        }
        sb.appendLine()

        if (payload.focusSessions.isNotEmpty()) {
            val totalHours = payload.focusSessions.sumOf { it.elapsedSeconds } / 3600.0
            sb.appendLine("## Focus Sessions (${"%.2f".format(totalHours)}h total)")
            for (s in payload.focusSessions.take(100)) {
                val date = LocalDate.ofEpochDay(s.logicalEpochDay)
                val mins = "%.1f".format(s.elapsedSeconds / 60.0)
                sb.appendLine("- $date · ${s.mode} · ${mins}m")
            }
        }
        return sb.toString()
    }

    private fun csvEscape(raw: String): String {
        val cleaned = raw.replace("\r", " ").replace("\n", " ")
        return if (cleaned.contains(',') || cleaned.contains('"')) {
            "\"${cleaned.replace("\"", "\"\"")}\""
        } else {
            cleaned
        }
    }
}
