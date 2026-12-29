package com.meatproxy.habittracker.core.domain.engine

import com.meatproxy.habittracker.core.domain.model.CompletionStatus
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitCompletion
import com.meatproxy.habittracker.core.domain.model.HabitType
import java.time.LocalDate
import java.util.UUID

enum class HabitTypeFamily {
    BOOLEAN,
    NUMERIC,
    QUIT;

    companion object {
        fun of(type: HabitType): HabitTypeFamily = when {
            type == HabitType.QUIT -> QUIT
            type.isNumeric -> NUMERIC
            else -> BOOLEAN
        }
    }
}

enum class TypeConversionMode {
    /** Keep existing habit and convert historical logs in-place to match the new type. */
    CONVERT_IN_PLACE,

    /** Archive the existing habit with its original logs intact and create a fresh habit of the new type. */
    ARCHIVE_AND_CREATE_NEW,
}

/**
 * Pure-Kotlin Option 1 Smart In-Place Converter for habit type transitions
 * (Yes/No <-> Numeric <-> Quit/Abstain).
 */
object HabitTypeConverter {

    fun isCrossFamilyChange(oldType: HabitType, newType: HabitType): Boolean =
        HabitTypeFamily.of(oldType) != HabitTypeFamily.of(newType)

    fun involvesQuit(oldType: HabitType, newType: HabitType): Boolean =
        isCrossFamilyChange(oldType, newType) &&
            (HabitTypeFamily.of(oldType) == HabitTypeFamily.QUIT || HabitTypeFamily.of(newType) == HabitTypeFamily.QUIT)

    /**
     * Converts [existingLogs] from [oldHabit] to [newHabit] so historical streaks and completions
     * stay faithful without losing data.
     */
    fun convertCompletions(
        oldHabit: Habit,
        newHabit: Habit,
        existingLogs: List<HabitCompletion>,
        today: LocalDate,
        nowEpochMs: Long,
    ): List<HabitCompletion> {
        val oldFam = HabitTypeFamily.of(oldHabit.type)
        val newFam = HabitTypeFamily.of(newHabit.type)
        if (oldFam == newFam) return existingLogs

        val todayEpoch = today.toEpochDay()
        val byDay = existingLogs.associateBy { it.epochDay }

        return when (oldFam to newFam) {
            // Yes/No -> Numeric: scale checked days to new targetValue so completed history stays green
            HabitTypeFamily.BOOLEAN to HabitTypeFamily.NUMERIC -> {
                existingLogs.mapNotNull { log ->
                    if (log.status == CompletionStatus.COMPLETED && log.value > 0.0) {
                        log.copy(
                            habitId = newHabit.id,
                            value = newHabit.targetValue.coerceAtLeast(0.1),
                            status = CompletionStatus.COMPLETED,
                            updatedAtEpochMs = nowEpochMs,
                        )
                    } else {
                        null
                    }
                }
            }

            // Numeric -> Yes/No: keep fulfilled days as COMPLETED (1.0), drop partial/unmet days
            HabitTypeFamily.NUMERIC to HabitTypeFamily.BOOLEAN -> {
                existingLogs.mapNotNull { log ->
                    val date = LocalDate.ofEpochDay(log.epochDay)
                    if (ScheduleEngine.isDayFulfilled(oldHabit, date, log)) {
                        log.copy(
                            habitId = newHabit.id,
                            value = 1.0,
                            status = CompletionStatus.COMPLETED,
                            updatedAtEpochMs = nowEpochMs,
                        )
                    } else {
                        null
                    }
                }
            }

            // Yes/No or Numeric -> Quit:
            // Past scheduled days (< today) that were NOT fulfilled become RELAPSE so historical streaks match;
            // fulfilled days (and today if unlogged) stay Clean (no RELAPSE row).
            HabitTypeFamily.BOOLEAN to HabitTypeFamily.QUIT,
            HabitTypeFamily.NUMERIC to HabitTypeFamily.QUIT,
            -> {
                val startEpoch = minOf(
                    oldHabit.startEpochDay,
                    existingLogs.minOfOrNull { it.epochDay } ?: oldHabit.startEpochDay,
                )
                val out = mutableListOf<HabitCompletion>()
                val relapseVal = newHabit.dailyCap?.let { it + 1.0 } ?: 0.0
                var cursor = startEpoch
                while (cursor < todayEpoch) {
                    val date = LocalDate.ofEpochDay(cursor)
                    val log = byDay[cursor]
                    if (!ScheduleEngine.isDayFulfilled(oldHabit, date, log)) {
                        out += HabitCompletion(
                            id = log?.id ?: UUID.randomUUID().toString(),
                            habitId = newHabit.id,
                            epochDay = cursor,
                            value = relapseVal,
                            status = CompletionStatus.RELAPSE,
                            updatedAtEpochMs = nowEpochMs,
                        )
                    }
                    cursor++
                }
                out
            }

            // Quit -> Yes/No or Numeric:
            // Clean days from startEpochDay..today become COMPLETED (targetValue for Numeric, 1.0 for Yes/No);
            // RELAPSE days become uncompleted (omitted).
            HabitTypeFamily.QUIT to HabitTypeFamily.BOOLEAN,
            HabitTypeFamily.QUIT to HabitTypeFamily.NUMERIC,
            -> {
                val startEpoch = oldHabit.startEpochDay
                val completedVal = if (newFam == HabitTypeFamily.NUMERIC) {
                    newHabit.targetValue.coerceAtLeast(0.1)
                } else {
                    1.0
                }
                val out = mutableListOf<HabitCompletion>()
                var cursor = startEpoch
                while (cursor <= todayEpoch) {
                    val date = LocalDate.ofEpochDay(cursor)
                    val log = byDay[cursor]
                    if (ScheduleEngine.isDayFulfilled(oldHabit, date, log)) {
                        out += HabitCompletion(
                            id = log?.id ?: UUID.randomUUID().toString(),
                            habitId = newHabit.id,
                            epochDay = cursor,
                            value = completedVal,
                            status = CompletionStatus.COMPLETED,
                            updatedAtEpochMs = nowEpochMs,
                        )
                    }
                    cursor++
                }
                out
            }

            else -> existingLogs
        }
    }
}
