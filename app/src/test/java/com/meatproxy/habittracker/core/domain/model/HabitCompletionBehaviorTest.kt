package com.meatproxy.habittracker.core.domain.model

import com.meatproxy.habittracker.features.backup.domain.BackupHabit
import com.meatproxy.habittracker.features.backup.domain.BackupSerializer
import com.meatproxy.habittracker.features.backup.domain.StrideBackupPayload
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitCompletionBehaviorTest {

    @Test
    fun `boolean habit hides from list widget and counts done when fulfilled`() {
        val habit = Habit(id = "h1", name = "Meditate", type = HabitType.BOOLEAN)
        assertFalse(habit.isDoneForTodayList(isFulfilled = false, isRelapse = false, hasLoggedCompletion = false))
        assertFalse(habit.shouldHideFromListWidget(isFulfilled = false, isRelapse = false, hasLoggedCompletion = false))

        assertTrue(habit.isDoneForTodayList(isFulfilled = true, isRelapse = false, hasLoggedCompletion = true))
        assertTrue(habit.shouldHideFromListWidget(isFulfilled = true, isRelapse = false, hasLoggedCompletion = true))
    }

    @Test
    fun `standard measured habit stays visible in list widgets even when fulfilled`() {
        val habit = Habit(
            id = "h2",
            name = "Water",
            type = HabitType.MEASURABLE,
            targetValue = 8.0,
            requireExactInput = false,
            completeWhenValueLogged = false,
        )
        assertTrue(habit.isDoneForTodayList(isFulfilled = true, isRelapse = false, hasLoggedCompletion = true))
        assertFalse(habit.shouldHideFromListWidget(isFulfilled = true, isRelapse = false, hasLoggedCompletion = true))
    }

    @Test
    fun `exact-input measured habit without completeWhenValueLogged stays visible in list widgets`() {
        val habit = Habit(
            id = "h3",
            name = "Sleep",
            type = HabitType.MEASURABLE,
            targetValue = 8.0,
            targetMode = TargetMode.IDEAL_RANGE,
            requireExactInput = true,
            completeWhenValueLogged = false,
        )
        assertFalse(habit.shouldHideFromListWidget(isFulfilled = true, isRelapse = false, hasLoggedCompletion = true))
        assertFalse(habit.isDoneForTodayList(isFulfilled = false, isRelapse = false, hasLoggedCompletion = true))
    }

    @Test
    fun `exact-input measured habit with completeWhenValueLogged hides once any value is logged`() {
        val sleepHabit = Habit(
            id = "h4",
            name = "Sleep",
            type = HabitType.MEASURABLE,
            targetValue = 8.0,
            targetMode = TargetMode.IDEAL_RANGE,
            requireExactInput = true,
            completeWhenValueLogged = true,
        )
        // Before logging today
        assertFalse(sleepHabit.isDoneForTodayList(isFulfilled = false, isRelapse = false, hasLoggedCompletion = false))
        assertFalse(sleepHabit.shouldHideFromListWidget(isFulfilled = false, isRelapse = false, hasLoggedCompletion = false))

        // After logging 5h (under target, so isFulfilled = false, but value is logged)
        assertTrue(sleepHabit.isDoneForTodayList(isFulfilled = false, isRelapse = false, hasLoggedCompletion = true))
        assertTrue(sleepHabit.shouldHideFromListWidget(isFulfilled = false, isRelapse = false, hasLoggedCompletion = true))

        // After logging 8h (on target)
        assertTrue(sleepHabit.isDoneForTodayList(isFulfilled = true, isRelapse = false, hasLoggedCompletion = true))
        assertTrue(sleepHabit.shouldHideFromListWidget(isFulfilled = true, isRelapse = false, hasLoggedCompletion = true))
    }

    @Test
    fun `at-most measured habit with completeWhenValueLogged hides once daily value is logged`() {
        val caffeine = Habit(
            id = "h5",
            name = "Caffeine",
            type = HabitType.MEASURABLE,
            targetValue = 200.0,
            targetMode = TargetMode.AT_MOST,
            requireExactInput = true,
            completeWhenValueLogged = true,
        )
        // At 0 (unlogged): AT_MOST is fulfilled by default, must NOT hide yet
        assertFalse(caffeine.isDoneForTodayList(isFulfilled = true, isRelapse = false, hasLoggedCompletion = false))
        assertFalse(caffeine.shouldHideFromListWidget(isFulfilled = true, isRelapse = false, hasLoggedCompletion = false))

        // Once daily value is explicitly logged: hides in Today & widgets
        assertTrue(caffeine.isDoneForTodayList(isFulfilled = true, isRelapse = false, hasLoggedCompletion = true))
        assertTrue(caffeine.shouldHideFromListWidget(isFulfilled = true, isRelapse = false, hasLoggedCompletion = true))
    }

    @Test
    fun `quit habit stays visible in list widgets and today list`() {
        val quit = Habit(id = "h6", name = "No Smoking", type = HabitType.QUIT)
        assertFalse(quit.isDoneForTodayList(isFulfilled = true, isRelapse = false, hasLoggedCompletion = false))
        assertFalse(quit.shouldHideFromListWidget(isFulfilled = true, isRelapse = false, hasLoggedCompletion = false))
        assertFalse(quit.shouldHideFromListWidget(isFulfilled = false, isRelapse = true, hasLoggedCompletion = true))
    }

    @Test
    fun `backup serializer preserves completeWhenValueLogged field`() {
        val payload = StrideBackupPayload(
            schemaVersion = StrideBackupPayload.CURRENT_SCHEMA_VERSION,
            exportedAtEpochMs = 1_700_000_000_000L,
            habits = listOf(
                BackupHabit(
                    id = "sleep-1",
                    name = "Sleep",
                    startEpochDay = 20_500L,
                    requireExactInput = true,
                    completeWhenValueLogged = true,
                ),
            ),
        )
        val json = BackupSerializer.encode(payload)
        val decoded = BackupSerializer.decodeAndValidate(json).getOrThrow()
        assertTrue(decoded.habits.single().requireExactInput)
        assertTrue(decoded.habits.single().completeWhenValueLogged)
    }
}
