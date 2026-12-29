package com.meatproxy.habittracker.core.domain.engine

import com.meatproxy.habittracker.core.domain.model.DailyScorePoint
import com.meatproxy.habittracker.core.domain.model.DayScheduleState
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitCompletion
import com.meatproxy.habittracker.core.domain.model.HabitScoreLevel
import com.meatproxy.habittracker.core.domain.model.HabitScoreSummary
import com.meatproxy.habittracker.core.domain.model.HabitType
import com.meatproxy.habittracker.core.domain.model.OverallHabitScore
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure-Kotlin Habit Score Engine (TickOff parity) with Smart Ramp-In weighting.
 *
 * Key properties:
 * 1. Each habit receives an exponentially smoothed consistency score in [0.0..100.0].
 * 2. Free/Rest days are neutral pass-throughs (never lower the score).
 * 3. Smart Ramp-In: Newly created habits carry maturity weight `min(1.0, evaluatedDays / 21.0)`
 *    so adding a new habit never drags down the user's overall Habit Score.
 * 4. An uncompleted "today" is excluded from penalty until end-of-day, while completing today
 *    immediately rewards the score.
 */
object HabitScoreEngine {

    private const val EMA_ALPHA = 0.085
    const val RAMP_UP_DAYS = 21.0

    val LEVELS: List<HabitScoreLevel> = listOf(
        HabitScoreLevel(1, "Seedling", 0, 9),
        HabitScoreLevel(2, "Starter", 10, 19),
        HabitScoreLevel(3, "Builder", 20, 29),
        HabitScoreLevel(4, "Explorer", 30, 39),
        HabitScoreLevel(5, "Steady", 40, 49),
        HabitScoreLevel(6, "Consistent", 50, 59),
        HabitScoreLevel(7, "Committed", 60, 69),
        HabitScoreLevel(8, "Disciplined", 70, 79),
        HabitScoreLevel(9, "Master", 80, 89),
        HabitScoreLevel(10, "Grandmaster", 90, 100),
    )

    fun levelForScore(score: Double): HabitScoreLevel {
        val rounded = score.roundToInt().coerceIn(0, 100)
        return LEVELS.firstOrNull { rounded in it.minScore..it.maxScore } ?: LEVELS.first()
    }

    fun calculateHabitScore(
        habit: Habit,
        completions: List<HabitCompletion>,
        today: LocalDate,
        firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
    ): HabitScoreSummary {
        val completionsByDay = completions.associateBy { it.epochDay }
        val todayEpoch = today.toEpochDay()

        if (todayEpoch < habit.startEpochDay) {
            return HabitScoreSummary(
                habitId = habit.id,
                score = 0.0,
                maturityWeight = 0.0,
                scheduledDaysEvaluated = 0,
            )
        }

        var ema: Double? = null
        var evaluatedDays = 0

        for (day in habit.startEpochDay..todayEpoch) {
            val date = LocalDate.ofEpochDay(day)
            val completion = completionsByDay[day]
            val state = ScheduleEngine.dayState(habit, date, completionsByDay, firstDayOfWeek)
            val ratio = ScheduleEngine.completionRatio(habit, date, completion).toDouble()

            val shouldEvaluate = when {
                state == DayScheduleState.BEFORE_START -> false
                state == DayScheduleState.FREE_REST_DAY -> ratio > 0.0 // Only reward bonus completions
                day == todayEpoch && habit.type != HabitType.QUIT && ratio <= 0.0 -> false // Grace for today
                else -> true
            }

            if (shouldEvaluate) {
                evaluatedDays++
                val dayScore = ratio * 100.0
                ema = if (ema == null) {
                    dayScore
                } else {
                    ema + EMA_ALPHA * (dayScore - ema)
                }
            }
        }

        val weight = min(1.0, evaluatedDays / RAMP_UP_DAYS)
        return HabitScoreSummary(
            habitId = habit.id,
            score = (ema ?: 0.0).coerceIn(0.0, 100.0),
            maturityWeight = weight,
            scheduledDaysEvaluated = evaluatedDays,
        )
    }

    fun calculateOverallScore(
        habits: List<Habit>,
        completionsByHabit: Map<String, List<HabitCompletion>>,
        today: LocalDate,
        firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
    ): OverallHabitScore {
        val activeHabits = habits.filter { !it.isArchived }
        val perHabit = activeHabits.map { habit ->
            calculateHabitScore(
                habit = habit,
                completions = completionsByHabit[habit.id].orEmpty(),
                today = today,
                firstDayOfWeek = firstDayOfWeek,
            )
        }

        val totalWeight = perHabit.sumOf { it.maturityWeight }
        val overall = if (totalWeight > 0.0) {
            perHabit.sumOf { it.score * it.maturityWeight } / totalWeight
        } else {
            0.0
        }.coerceIn(0.0, 100.0)

        return OverallHabitScore(
            score = overall,
            level = levelForScore(overall),
            perHabitScores = perHabit,
        )
    }

    fun calculateScoreTrend(
        habits: List<Habit>,
        completionsByHabit: Map<String, List<HabitCompletion>>,
        startDate: LocalDate,
        endDate: LocalDate,
        firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
    ): List<DailyScorePoint> {
        if (endDate.isBefore(startDate)) return emptyList()
        val points = mutableListOf<DailyScorePoint>()
        var day = startDate
        while (!day.isAfter(endDate)) {
            val result = calculateOverallScore(habits, completionsByHabit, day, firstDayOfWeek)
            points += DailyScorePoint(epochDay = day.toEpochDay(), score = result.score)
            day = day.plusDays(1)
        }
        return points
    }
}
