package com.meatproxy.habittracker.core.domain.model

import kotlinx.serialization.Serializable
import java.time.DayOfWeek
import java.time.LocalDate

enum class HabitType {
    BOOLEAN,
    COUNTED,
    MEASURABLE,
    DURATION,
    QUIT;

    val isNumeric: Boolean
        get() = this == COUNTED || this == MEASURABLE || this == DURATION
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
 * Determines how numeric values (COUNTED / MEASURABLE / DURATION) are evaluated against [Habit.targetValue].
 * - [AT_LEAST]: `value >= targetValue` is optimal (default). More is better.
 * - [AT_MOST]: `value <= targetValue` is optimal (used for negative/limiting numeric habits). Less is better.
 * - [IDEAL_RANGE]: Values within `idealTolerance` of `targetValue` are optimal;
 *   both `value < targetValue` AND `value > targetValue` are flagged as worse/bad (e.g. 8h Sleep: 5h bad, 11h bad).
 */
enum class TargetMode {
    AT_LEAST,
    AT_MOST,
    IDEAL_RANGE,
}

/**
 * Global/reusable color-phase evaluation presets for numeric habit heatmaps and indicators.
 */
enum class ColorPhasePreset(
    val displayName: String,
    val previewColors: List<Long>,
) {
    CLASSIC_RED_GREEN(
        displayName = "Classic Red → Green",
        previewColors = listOf(0xFFDC2626, 0xFFF59E0B, 0xFF84CC16, 0xFF10B981),
    ),
    HABIT_ACCENT(
        displayName = "Habit Accent",
        previewColors = listOf(0xFF94A3B8, 0xFF60A5FA, 0xFF3B82F6, 0xFF2563EB),
    ),
    THEME_COLOR(
        displayName = "Main Theme Color",
        previewColors = listOf(0xFF64748B, 0xFF38BDF8, 0xFF10B981, 0xFF059669),
    ),
    SLEEP_SPECTRUM(
        displayName = "Under / Over Spectrum",
        previewColors = listOf(0xFFDC2626, 0xFF264D3E, 0xFF10B981, 0xFFD97706, 0xFFDC2626),
    ),
    OCEAN_DEPTH(
        displayName = "Ocean Depth",
        previewColors = listOf(0xFF475569, 0xFF0284C7, 0xFF06B6D4, 0xFF14B8A6),
    ),
    SUNSET_WARM(
        displayName = "Sunset Warm",
        previewColors = listOf(0xFFBE123C, 0xFFEA580C, 0xFFF59E0B, 0xFFFACC15),
    ),
}

/**
 * Per-habit color-phase mode stored in Room (backward-compatible TEXT enum).
 * - [AUTOMATIC]: Inherits the global [ColorPhasePreset] selected in Settings.
 * - Preset modes: Explicit per-habit override of the color-phase palette.
 * - [CUSTOM_STOPS]: Uses exact user-defined [ColorPhaseStop] thresholds and colors.
 */
enum class ColorPhaseMode {
    AUTOMATIC,
    CLASSIC_RED_GREEN,
    HABIT_ACCENT,
    THEME_COLOR,
    SLEEP_SPECTRUM,
    OCEAN_DEPTH,
    SUNSET_WARM,
    CUSTOM_STOPS;

    fun toPresetOrNull(): ColorPhasePreset? = when (this) {
        CLASSIC_RED_GREEN -> ColorPhasePreset.CLASSIC_RED_GREEN
        HABIT_ACCENT -> ColorPhasePreset.HABIT_ACCENT
        THEME_COLOR -> ColorPhasePreset.THEME_COLOR
        SLEEP_SPECTRUM -> ColorPhasePreset.SLEEP_SPECTRUM
        OCEAN_DEPTH -> ColorPhasePreset.OCEAN_DEPTH
        SUNSET_WARM -> ColorPhasePreset.SUNSET_WARM
        AUTOMATIC, CUSTOM_STOPS -> null
    }
}

/**
 * User-customizable default Agenda / Time-of-Day preset times (minutes since midnight).
 */
data class AgendaTimePresets(
    val morningMinutes: Int = DEFAULT_MORNING_MINUTES,
    val afternoonMinutes: Int = DEFAULT_AFTERNOON_MINUTES,
    val eveningMinutes: Int = DEFAULT_EVENING_MINUTES,
    val nightMinutes: Int = DEFAULT_NIGHT_MINUTES,
) {
    fun formatMinutes(minutes: Int): String {
        val clamped = minutes.coerceIn(0, 23 * 60 + 59)
        return "%02d:%02d".format(clamped / 60, clamped % 60)
    }

    companion object {
        const val DEFAULT_MORNING_MINUTES: Int = 8 * 60
        const val DEFAULT_AFTERNOON_MINUTES: Int = 13 * 60
        const val DEFAULT_EVENING_MINUTES: Int = 19 * 60
        const val DEFAULT_NIGHT_MINUTES: Int = 21 * 60
    }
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
    val startEpochDay: Long = 0L,
    val dueMinutesOfDay: Int? = null,
    val streakGoal: Int? = null,
    val projectId: String? = null,
    val stretchValue: Double? = null,
    val dailyCap: Double? = null,
    val reminderUrgency: ReminderUrgency = ReminderUrgency.STANDARD,
    val timerEnabled: Boolean = false,
    val timerAutoLog: Boolean = false,
    val requireExactInput: Boolean = false,
    val completeWhenValueLogged: Boolean = false,
    val syncChecklistWithCompletion: Boolean = false,
    val sortOrder: Int = 0,
    val isArchived: Boolean = false,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L,
) {
    val startDate: LocalDate get() = LocalDate.ofEpochDay(startEpochDay)

    /**
     * True when this habit should be treated as "done for today" in daily lists & auto-collapse.
     * When [requireExactInput] && [completeWhenValueLogged] are enabled on a measured habit,
     * logging any daily value counts it done for today (so it can hide) without altering streak/heatmap accuracy.
     */
    fun isDoneForTodayList(
        isFulfilled: Boolean,
        isRelapse: Boolean,
        hasLoggedCompletion: Boolean,
    ): Boolean = when {
        type.isNumeric && requireExactInput && completeWhenValueLogged -> hasLoggedCompletion && !isRelapse
        type == HabitType.BOOLEAN -> isFulfilled && !isRelapse
        type.isNumeric && targetMode == TargetMode.AT_MOST -> false
        type == HabitType.QUIT -> false
        else -> isFulfilled && !isRelapse
    }

    /**
     * True when this habit should be hidden from multi-item home-screen widgets once done.
     * Measured habits only hide when [requireExactInput] && [completeWhenValueLogged] is enabled
     * and a value has been logged today.
     */
    fun shouldHideFromListWidget(
        isFulfilled: Boolean,
        isRelapse: Boolean,
        hasLoggedCompletion: Boolean,
    ): Boolean = when {
        type == HabitType.BOOLEAN -> isFulfilled && !isRelapse
        type.isNumeric -> requireExactInput && completeWhenValueLogged && hasLoggedCompletion && !isRelapse
        else -> false
    }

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

/**
 * Pure-Kotlin helper validating and converting time units for Focus Timer auto-logging.
 */
object HabitTimerUnits {
    private val SECOND_UNITS = setOf("s", "sec", "secs", "second", "seconds")
    private val MINUTE_UNITS = setOf("m", "min", "mins", "minute", "minutes")
    private val HOUR_UNITS = setOf("h", "hr", "hrs", "hour", "hours")

    fun isTimeUnit(unit: String): Boolean {
        val norm = unit.trim().lowercase()
        return norm in SECOND_UNITS || norm in MINUTE_UNITS || norm in HOUR_UNITS
    }

    fun convertSecondsToUnit(elapsedSeconds: Int, unit: String): Double? {
        if (elapsedSeconds <= 0) return null
        val norm = unit.trim().lowercase()
        return when {
            norm in SECOND_UNITS -> elapsedSeconds.toDouble()
            norm in MINUTE_UNITS -> (kotlin.math.round((elapsedSeconds / 60.0) * 10.0) / 10.0).coerceAtLeast(0.1)
            norm in HOUR_UNITS -> (kotlin.math.round((elapsedSeconds / 3600.0) * 100.0) / 100.0).coerceAtLeast(0.01)
            else -> null
        }
    }

    fun defaultTimerMinutesFor(habit: Habit): Int {
        if (!habit.type.isNumeric) return 25
        val norm = habit.unit.trim().lowercase()
        val mins = when {
            norm in HOUR_UNITS -> (habit.targetValue * 60.0).toInt()
            norm in MINUTE_UNITS -> habit.targetValue.toInt()
            norm in SECOND_UNITS -> ((habit.targetValue + 59.0) / 60.0).toInt()
            else -> 25
        }
        return mins.coerceIn(5, 180)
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
