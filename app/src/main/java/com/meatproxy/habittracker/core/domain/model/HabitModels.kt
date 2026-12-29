package com.meatproxy.habittracker.core.domain.model

import kotlinx.serialization.Serializable
import java.time.DayOfWeek
import java.time.LocalDate

enum class HabitType {
    BOOLEAN,
    COUNTED,
    MEASURABLE,
    QUIT,
}

enum class IconType {
    VECTOR,
    EMOJI,
}

enum class ScheduleType {
    DAILY,
    SPECIFIC_WEEKDAYS,
    TIMES_PER_WEEK,
    TIMES_PER_MONTH,
    EVERY_N_DAYS,
}

enum class CompletionStatus {
    COMPLETED,
    PARTIAL,
    SKIPPED_FREE_DAY,
    RELAPSE,
}

enum class DayScheduleState {
    BEFORE_START,
    SCHEDULED,
    FREE_REST_DAY,
}

/**
 * Determines how numeric values (COUNTED / MEASURABLE) are evaluated against [Habit.targetValue].
 * - [AT_LEAST]: `value >= targetValue` is optimal (default).
 * - [IDEAL_RANGE]: Values closer to `targetValue` (within `idealTolerance`) are optimal;
 *   both `value < targetValue` AND `value > targetValue` are worse (e.g., Sleep hours).
 */
enum class TargetMode {
    AT_LEAST,
    IDEAL_RANGE,
}

/**
 * Determines how heatmap tile colors are assigned when [TargetMode.IDEAL_RANGE] is active.
 * - [AUTOMATIC]: Automatically computes multi-phase colors (red -> muted -> green -> bright ideal -> amber/red).
 * - [CUSTOM_STOPS]: Uses exact user-defined [ColorPhaseStop] thresholds and colors.
 */
enum class ColorPhaseMode {
    AUTOMATIC,
    CUSTOM_STOPS,
}

/**
 * A single user-configured threshold stop for [ColorPhaseMode.CUSTOM_STOPS].
 * Evaluated in ascending order of [maxValue]; a `null` [maxValue] acts as the upper catch-all (e.g. "9h+").
 */
@Serializable
data class ColorPhaseStop(
    val maxValue: Double? = null,
    val colorHex: Long,
    val label: String = "",
)

data class Habit(
    val id: String,
    val name: String,
    val description: String = "",
    val type: HabitType = HabitType.BOOLEAN,
    val colorKey: String = "emerald",
    val iconType: IconType = IconType.VECTOR,
    val iconValue: String = "check_circle",
    val targetValue: Double = 1.0,
    val unit: String = "",
    val targetMode: TargetMode = TargetMode.AT_LEAST,
    val idealTolerance: Double = 0.5,
    val colorPhaseMode: ColorPhaseMode = ColorPhaseMode.AUTOMATIC,
    val customColorStops: List<ColorPhaseStop> = emptyList(),
    val scheduleType: ScheduleType = ScheduleType.DAILY,
    val scheduleDaysMask: Int = ALL_DAYS_MASK,
    val scheduleTargetCount: Int = 1,
    val startEpochDay: Long = LocalDate.now().toEpochDay(),
    val dueMinutesOfDay: Int? = null,
    val streakGoal: Int? = null,
    val sortOrder: Int = 0,
    val isArchived: Boolean = false,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L,
) {
    val startDate: LocalDate get() = LocalDate.ofEpochDay(startEpochDay)

    fun isWeekdaySelected(dayOfWeek: DayOfWeek): Boolean {
        val bit = 1 shl (dayOfWeek.value - 1)
        return (scheduleDaysMask and bit) != 0
    }

    companion object {
        const val ALL_DAYS_MASK: Int = 0b1111111 // Mon..Sun

        fun maskFromDays(days: Set<DayOfWeek>): Int {
            var mask = 0
            for (day in days) {
                mask = mask or (1 shl (day.value - 1))
            }
            return mask
        }

        fun daysFromMask(mask: Int): Set<DayOfWeek> =
            DayOfWeek.entries.filter { (mask and (1 shl (it.value - 1))) != 0 }.toSet()
    }
}

data class HabitCompletion(
    val id: String,
    val habitId: String,
    val epochDay: Long,
    val value: Double,
    val status: CompletionStatus,
    val updatedAtEpochMs: Long = 0L,
) {
    val date: LocalDate get() = LocalDate.ofEpochDay(epochDay)
}

data class ChecklistItem(
    val id: String,
    val habitId: String,
    val title: String,
    val sortOrder: Int = 0,
    val dueMinutesOfDay: Int? = null,
    val reminderEnabled: Boolean = false,
)

data class ChecklistCompletion(
    val checklistItemId: String,
    val epochDay: Long,
    val isCompleted: Boolean,
)

data class JournalEntry(
    val id: String,
    val habitId: String,
    val epochDay: Long,
    val noteMarkdown: String,
    val moodTag: String? = null,
    val photos: List<JournalPhoto> = emptyList(),
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L,
) {
    val date: LocalDate get() = LocalDate.ofEpochDay(epochDay)
}

data class JournalPhoto(
    val id: String,
    val journalEntryId: String,
    val fileName: String,
    val thumbnailFileName: String,
    val sortOrder: Int = 0,
    val createdAtEpochMs: Long = 0L,
)

data class Category(
    val id: String,
    val name: String,
    val colorKey: String = "slate",
    val sortOrder: Int = 0,
)

data class HabitReminder(
    val id: String,
    val habitId: String,
    val minutesOfDay: Int,
    val daysMask: Int = Habit.ALL_DAYS_MASK,
    val isEnabled: Boolean = true,
    val customMessage: String? = null,
)

data class StreakSummary(
    val currentStreak: Int,
    val bestStreak: Int,
    val totalCompletions: Int,
    val isCompletedToday: Boolean,
    val consistencyPercent: Double,
)

data class HabitScoreLevel(
    val level: Int,
    val title: String,
    val minScore: Int,
    val maxScore: Int,
)

data class HabitScoreSummary(
    val habitId: String,
    val score: Double,
    val maturityWeight: Double,
    val scheduledDaysEvaluated: Int,
)

data class OverallHabitScore(
    val score: Double,
    val level: HabitScoreLevel,
    val perHabitScores: List<HabitScoreSummary>,
)

data class DailyScorePoint(
    val epochDay: Long,
    val score: Double,
)
