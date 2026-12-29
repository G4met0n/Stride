package com.meatproxy.habittracker.features.focus.domain

import com.meatproxy.habittracker.core.domain.model.EntityOwnerType
import com.meatproxy.habittracker.core.domain.model.FocusMode

enum class PomodoroPhase {
    WORK,
    BREAK,
}

data class FocusTimerSnapshot(
    val isActive: Boolean = false,
    val isRunning: Boolean = false,
    val mode: FocusMode = FocusMode.POMODORO,
    val phase: PomodoroPhase = PomodoroPhase.WORK,
    val completedCycles: Int = 0,
    val workSeconds: Int = 25 * 60,
    val breakSeconds: Int = 5 * 60,
    val plannedSeconds: Int = 25 * 60,
    val accumulatedSeconds: Int = 0,
    val phaseStartedAtEpochMs: Long = 0L,
    val sessionStartedAtEpochMs: Long = 0L,
    val logicalStartEpochDay: Long = 0L,
    val ownerType: EntityOwnerType? = null,
    val ownerId: String? = null,
    val ownerTitle: String = "Focus Session",
    val projectId: String? = null,
) {
    fun currentElapsedSeconds(nowEpochMs: Long): Int {
        if (!isActive) return 0
        val runningDelta = if (isRunning && phaseStartedAtEpochMs > 0L) {
            ((nowEpochMs - phaseStartedAtEpochMs) / 1000L).coerceAtLeast(0L).toInt()
        } else {
            0
        }
        return accumulatedSeconds + runningDelta
    }

    fun remainingSeconds(nowEpochMs: Long): Int = when (mode) {
        FocusMode.STOPWATCH -> currentElapsedSeconds(nowEpochMs)
        FocusMode.COUNTDOWN, FocusMode.POMODORO -> (plannedSeconds - currentElapsedSeconds(nowEpochMs)).coerceAtLeast(0)
    }

    fun isPhaseFinished(nowEpochMs: Long): Boolean = when (mode) {
        FocusMode.STOPWATCH -> false
        FocusMode.COUNTDOWN, FocusMode.POMODORO -> isActive && currentElapsedSeconds(nowEpochMs) >= plannedSeconds
    }
}

/**
 * Pure-Kotlin state machine for Pomodoro, Countdown, and Stopwatch sessions.
 * All elapsed calculations derive from persisted timestamps so backgrounding or process death never loses time.
 */
object FocusTimerEngine {

    fun start(
        mode: FocusMode,
        plannedSeconds: Int,
        workSeconds: Int = 25 * 60,
        breakSeconds: Int = 5 * 60,
        nowEpochMs: Long,
        logicalStartEpochDay: Long,
        ownerType: EntityOwnerType? = null,
        ownerId: String? = null,
        ownerTitle: String = "Focus Session",
        projectId: String? = null,
    ): FocusTimerSnapshot {
        val target = when (mode) {
            FocusMode.POMODORO -> workSeconds.coerceAtLeast(60)
            FocusMode.COUNTDOWN -> plannedSeconds.coerceAtLeast(60)
            FocusMode.STOPWATCH -> 0
        }
        return FocusTimerSnapshot(
            isActive = true,
            isRunning = true,
            mode = mode,
            phase = PomodoroPhase.WORK,
            completedCycles = 0,
            workSeconds = workSeconds.coerceAtLeast(60),
            breakSeconds = breakSeconds.coerceAtLeast(60),
            plannedSeconds = target,
            accumulatedSeconds = 0,
            phaseStartedAtEpochMs = nowEpochMs,
            sessionStartedAtEpochMs = nowEpochMs,
            logicalStartEpochDay = logicalStartEpochDay,
            ownerType = ownerType,
            ownerId = ownerId,
            ownerTitle = ownerTitle,
            projectId = projectId,
        )
    }

    fun pause(state: FocusTimerSnapshot, nowEpochMs: Long): FocusTimerSnapshot {
        if (!state.isActive || !state.isRunning) return state
        return state.copy(
            isRunning = false,
            accumulatedSeconds = state.currentElapsedSeconds(nowEpochMs),
            phaseStartedAtEpochMs = 0L,
        )
    }

    fun resume(state: FocusTimerSnapshot, nowEpochMs: Long): FocusTimerSnapshot {
        if (!state.isActive || state.isRunning) return state
        return state.copy(
            isRunning = true,
            phaseStartedAtEpochMs = nowEpochMs,
        )
    }

    fun advancePomodoroPhase(state: FocusTimerSnapshot, nowEpochMs: Long): FocusTimerSnapshot {
        if (!state.isActive || state.mode != FocusMode.POMODORO) return state
        return if (state.phase == PomodoroPhase.WORK) {
            state.copy(
                phase = PomodoroPhase.BREAK,
                completedCycles = state.completedCycles + 1,
                plannedSeconds = state.breakSeconds,
                accumulatedSeconds = 0,
                phaseStartedAtEpochMs = nowEpochMs,
                isRunning = true,
            )
        } else {
            state.copy(
                phase = PomodoroPhase.WORK,
                plannedSeconds = state.workSeconds,
                accumulatedSeconds = 0,
                phaseStartedAtEpochMs = nowEpochMs,
                sessionStartedAtEpochMs = nowEpochMs,
                isRunning = true,
            )
        }
    }

    fun formatDuration(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val hours = safe / 3600
        val mins = (safe % 3600) / 60
        val secs = safe % 60
        return if (hours > 0) {
            "%d:%02d:%02d".format(hours, mins, secs)
        } else {
            "%02d:%02d".format(mins, secs)
        }
    }
}
