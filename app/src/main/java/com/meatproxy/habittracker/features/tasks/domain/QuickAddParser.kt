package com.meatproxy.habittracker.features.tasks.domain

import com.meatproxy.habittracker.core.domain.model.TaskPriority
import java.time.DayOfWeek
import java.time.LocalDate

data class ParsedQuickAdd(
    val title: String,
    val projectName: String? = null,
    val tagNames: List<String> = emptyList(),
    val priority: TaskPriority = TaskPriority.P4,
    val dueDate: LocalDate? = null,
    val dueMinutesOfDay: Int? = null,
)

/**
 * Pure-Kotlin inline quick-add parser supporting:
 * - `#tag` or `@tag` (unified tags, multiple supported)
 * - `!1`..`!4` or `p1`..`p4` priority tokens
 * - `today`, `tomorrow`/`tmr`, weekdays (`mon`..`sun`), `in Nd` / `+Nd`
 * - Times: `5pm`, `5:30pm`, `9am`, `17:30`
 */
object QuickAddParser {

    private val priorityRegex = Regex("^(?:!([1-4])|[pP]([1-4]))$")
    private val tagRegex = Regex("^[#@]([A-Za-z0-9_\\-]+)$")
    private val plusDaysRegex = Regex("^\\+(\\d{1,3})d$", RegexOption.IGNORE_CASE)
    private val time12hRegex = Regex("^(\\d{1,2})(?::(\\d{2}))?(am|pm)$", RegexOption.IGNORE_CASE)
    private val time24hRegex = Regex("^([01]?\\d|2[0-3]):([0-5]\\d)$")

    private val weekdayMap = mapOf(
        "mon" to DayOfWeek.MONDAY, "monday" to DayOfWeek.MONDAY,
        "tue" to DayOfWeek.TUESDAY, "tues" to DayOfWeek.TUESDAY, "tuesday" to DayOfWeek.TUESDAY,
        "wed" to DayOfWeek.WEDNESDAY, "wednesday" to DayOfWeek.WEDNESDAY,
        "thu" to DayOfWeek.THURSDAY, "thur" to DayOfWeek.THURSDAY, "thurs" to DayOfWeek.THURSDAY, "thursday" to DayOfWeek.THURSDAY,
        "fri" to DayOfWeek.FRIDAY, "friday" to DayOfWeek.FRIDAY,
        "sat" to DayOfWeek.SATURDAY, "saturday" to DayOfWeek.SATURDAY,
        "sun" to DayOfWeek.SUNDAY, "sunday" to DayOfWeek.SUNDAY,
    )

    fun parse(rawInput: String, today: LocalDate): ParsedQuickAdd {
        val tokens = rawInput.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return ParsedQuickAdd(title = "")

        val titleParts = mutableListOf<String>()
        val projectName: String? = null
        val tags = mutableListOf<String>()
        var priority = TaskPriority.P4
        var dueDate: LocalDate? = null
        var dueMinutes: Int? = null

        var i = 0
        while (i < tokens.size) {
            val token = tokens[i]
            val lower = token.lowercase()

            // Handle two-token "in 3d" / "in 3 days"
            if (lower == "in" && i + 1 < tokens.size) {
                val next = tokens[i + 1].lowercase()
                val compactDays = Regex("^(\\d{1,3})d$").matchEntire(next)?.groupValues?.get(1)?.toLongOrNull()
                if (compactDays != null) {
                    dueDate = today.plusDays(compactDays)
                    i += 2
                    continue
                }
                val num = next.toLongOrNull()
                if (num != null && i + 2 < tokens.size && tokens[i + 2].lowercase() in setOf("d", "day", "days")) {
                    dueDate = today.plusDays(num)
                    i += 3
                    continue
                }
            }

            // Priority !1..!4 / p1..p4
            val pMatch = priorityRegex.matchEntire(token)
            if (pMatch != null) {
                val level = (pMatch.groupValues[1].ifEmpty { pMatch.groupValues[2] }).toInt()
                priority = TaskPriority.fromLevel(level)
                i++
                continue
            }

            // Unified #tag / @tag
            val tagMatch = tagRegex.matchEntire(token)
            if (tagMatch != null) {
                val tag = tagMatch.groupValues[1]
                if (tags.none { it.equals(tag, ignoreCase = true) }) tags += tag
                i++
                continue
            }

            // Relative dates
            if (lower == "today" || lower == "tod") {
                dueDate = today
                i++
                continue
            }
            if (lower == "tomorrow" || lower == "tmr" || lower == "tmrw") {
                dueDate = today.plusDays(1)
                i++
                continue
            }
            val plusDays = plusDaysRegex.matchEntire(token)?.groupValues?.get(1)?.toLongOrNull()
            if (plusDays != null) {
                dueDate = today.plusDays(plusDays)
                i++
                continue
            }
            val targetDow = weekdayMap[lower]
            if (targetDow != null) {
                dueDate = nextWeekday(today, targetDow)
                i++
                continue
            }

            // Time 12h (e.g. 5pm, 9:30am)
            val m12 = time12hRegex.matchEntire(token)
            if (m12 != null) {
                val rawHour = m12.groupValues[1].toInt()
                val minute = m12.groupValues[2].toIntOrNull() ?: 0
                val ampm = m12.groupValues[3].lowercase()
                if (rawHour in 1..12 && minute in 0..59) {
                    val hour24 = when {
                        ampm == "am" && rawHour == 12 -> 0
                        ampm == "pm" && rawHour != 12 -> rawHour + 12
                        else -> rawHour
                    }
                    dueMinutes = hour24 * 60 + minute
                    if (dueDate == null) dueDate = today
                    i++
                    continue
                }
            }

            // Time 24h (e.g. 17:30)
            val m24 = time24hRegex.matchEntire(token)
            if (m24 != null) {
                val hour = m24.groupValues[1].toInt()
                val minute = m24.groupValues[2].toInt()
                dueMinutes = hour * 60 + minute
                if (dueDate == null) dueDate = today
                i++
                continue
            }

            titleParts += token
            i++
        }

        val cleanTitle = titleParts.joinToString(" ").trim()
        return ParsedQuickAdd(
            title = cleanTitle.ifEmpty { rawInput.trim() },
            projectName = projectName,
            tagNames = tags,
            priority = priority,
            dueDate = dueDate,
            dueMinutesOfDay = dueMinutes,
        )
    }

    private fun nextWeekday(today: LocalDate, target: DayOfWeek): LocalDate {
        val diff = (target.value - today.dayOfWeek.value + 7) % 7
        val offset = if (diff == 0) 7L else diff.toLong()
        return today.plusDays(offset)
    }
}
