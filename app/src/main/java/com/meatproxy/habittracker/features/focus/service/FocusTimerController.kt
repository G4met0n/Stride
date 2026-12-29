package com.meatproxy.habittracker.features.focus.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.meatproxy.habittracker.core.domain.model.EntityOwnerType
import com.meatproxy.habittracker.core.domain.model.FocusMode
import com.meatproxy.habittracker.core.domain.time.DateProvider
import com.meatproxy.habittracker.features.focus.data.FocusRepository
import com.meatproxy.habittracker.features.focus.domain.FocusTimerEngine
import com.meatproxy.habittracker.features.focus.domain.FocusTimerSnapshot
import com.meatproxy.habittracker.features.focus.domain.PomodoroPhase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

data class FocusTimerUiState(
    val snapshot: FocusTimerSnapshot = FocusTimerSnapshot(),
    val displaySeconds: Int = 0,
    val elapsedSeconds: Int = 0,
) {
    val isActive: Boolean get() = snapshot.isActive
    val isRunning: Boolean get() = snapshot.isRunning
    val formattedTime: String get() = FocusTimerEngine.formatDuration(displaySeconds)
}

@Singleton
class FocusTimerController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val focusRepository: FocusRepository,
    private val dateProvider: DateProvider,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val prefs = context.getSharedPreferences("stride_focus_timer_state", Context.MODE_PRIVATE)
    private var tickerJob: Job? = null

    private val _uiState = MutableStateFlow(restorePersistedState())
    val uiState: StateFlow<FocusTimerUiState> = _uiState.asStateFlow()

    init {
        if (_uiState.value.snapshot.isActive && _uiState.value.snapshot.isRunning) {
            ensureTickerRunning()
        }
    }

    fun startSession(
        mode: FocusMode,
        plannedSeconds: Int,
        workSeconds: Int = 25 * 60,
        breakSeconds: Int = 5 * 60,
        ownerType: EntityOwnerType? = null,
        ownerId: String? = null,
        ownerTitle: String = "Focus Session",
        projectId: String? = null,
    ) {
        val now = dateProvider.nowEpochMs()
        val snap = FocusTimerEngine.start(
            mode = mode,
            plannedSeconds = plannedSeconds,
            workSeconds = workSeconds,
            breakSeconds = breakSeconds,
            nowEpochMs = now,
            logicalStartEpochDay = dateProvider.today().toEpochDay(),
            ownerType = ownerType,
            ownerId = ownerId,
            ownerTitle = ownerTitle,
            projectId = projectId,
        )
        updateSnapshot(snap, now)
        ensureTickerRunning()
        startOrUpdateService()
    }

    fun togglePauseResume() {
        val now = dateProvider.nowEpochMs()
        val current = _uiState.value.snapshot
        if (!current.isActive) return
        val next = if (current.isRunning) {
            FocusTimerEngine.pause(current, now)
        } else {
            FocusTimerEngine.resume(current, now)
        }
        updateSnapshot(next, now)
        if (next.isRunning) ensureTickerRunning() else tickerJob?.cancel()
        startOrUpdateService()
    }

    fun stopAndSave() {
        val now = dateProvider.nowEpochMs()
        val snap = _uiState.value.snapshot
        if (!snap.isActive) return
        val elapsed = snap.currentElapsedSeconds(now)
        val shouldRecord = snap.mode != FocusMode.POMODORO || snap.phase == PomodoroPhase.WORK

        tickerJob?.cancel()
        clearPersistedState()
        _uiState.value = FocusTimerUiState()
        stopService()

        if (shouldRecord && elapsed >= 5) {
            scope.launch(Dispatchers.IO) {
                focusRepository.recordSession(
                    ownerType = snap.ownerType,
                    ownerId = snap.ownerId,
                    projectId = snap.projectId,
                    mode = snap.mode,
                    startedAtEpochMs = snap.sessionStartedAtEpochMs,
                    endedAtEpochMs = now,
                    plannedSeconds = snap.plannedSeconds,
                    elapsedSeconds = elapsed,
                    logicalEpochDay = snap.logicalStartEpochDay,
                )
            }
        }
    }

    fun discard() {
        tickerJob?.cancel()
        clearPersistedState()
        _uiState.value = FocusTimerUiState()
        stopService()
    }

    private fun ensureTickerRunning() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (true) {
                val now = dateProvider.nowEpochMs()
                val snap = _uiState.value.snapshot
                if (!snap.isActive || !snap.isRunning) break

                if (snap.isPhaseFinished(now)) {
                    handlePhaseCompletion(snap, now)
                } else {
                    emitTick(snap, now)
                }
                delay(1000L)
            }
        }
    }

    private suspend fun handlePhaseCompletion(snap: FocusTimerSnapshot, now: Long) {
        if (snap.mode == FocusMode.POMODORO) {
            if (snap.phase == PomodoroPhase.WORK) {
                focusRepository.recordSession(
                    ownerType = snap.ownerType,
                    ownerId = snap.ownerId,
                    projectId = snap.projectId,
                    mode = snap.mode,
                    startedAtEpochMs = snap.sessionStartedAtEpochMs,
                    endedAtEpochMs = now,
                    plannedSeconds = snap.plannedSeconds,
                    elapsedSeconds = snap.plannedSeconds,
                    logicalEpochDay = snap.logicalStartEpochDay,
                )
            }
            val next = FocusTimerEngine.advancePomodoroPhase(snap, now)
            updateSnapshot(next, now)
            startOrUpdateService()
        } else {
            // Countdown finished
            clearPersistedState()
            _uiState.value = FocusTimerUiState()
            stopService()
            focusRepository.recordSession(
                ownerType = snap.ownerType,
                ownerId = snap.ownerId,
                projectId = snap.projectId,
                mode = snap.mode,
                startedAtEpochMs = snap.sessionStartedAtEpochMs,
                endedAtEpochMs = now,
                plannedSeconds = snap.plannedSeconds,
                elapsedSeconds = snap.plannedSeconds,
                logicalEpochDay = snap.logicalStartEpochDay,
            )
        }
    }

    private fun updateSnapshot(snap: FocusTimerSnapshot, now: Long) {
        persistState(snap)
        emitTick(snap, now)
    }

    private fun emitTick(snap: FocusTimerSnapshot, now: Long) {
        _uiState.value = FocusTimerUiState(
            snapshot = snap,
            displaySeconds = snap.remainingSeconds(now),
            elapsedSeconds = snap.currentElapsedSeconds(now),
        )
    }

    private fun startOrUpdateService() {
        runCatching {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = FocusTimerService.ACTION_SYNC
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }

    private fun stopService() {
        runCatching {
            context.stopService(Intent(context, FocusTimerService::class.java))
        }
    }

    private fun persistState(s: FocusTimerSnapshot) {
        prefs.edit()
            .putBoolean("active", s.isActive)
            .putBoolean("running", s.isRunning)
            .putString("mode", s.mode.name)
            .putString("phase", s.phase.name)
            .putInt("cycles", s.completedCycles)
            .putInt("workSec", s.workSeconds)
            .putInt("breakSec", s.breakSeconds)
            .putInt("plannedSec", s.plannedSeconds)
            .putInt("accumSec", s.accumulatedSeconds)
            .putLong("phaseStart", s.phaseStartedAtEpochMs)
            .putLong("sessionStart", s.sessionStartedAtEpochMs)
            .putLong("logicalDay", s.logicalStartEpochDay)
            .putString("ownerType", s.ownerType?.name)
            .putString("ownerId", s.ownerId)
            .putString("ownerTitle", s.ownerTitle)
            .putString("projectId", s.projectId)
            .apply()
    }

    private fun clearPersistedState() {
        prefs.edit().clear().apply()
    }

    private fun restorePersistedState(): FocusTimerUiState {
        if (!prefs.getBoolean("active", false)) return FocusTimerUiState()
        val snap = FocusTimerSnapshot(
            isActive = true,
            isRunning = prefs.getBoolean("running", false),
            mode = runCatching { FocusMode.valueOf(prefs.getString("mode", "POMODORO")!!) }.getOrDefault(FocusMode.POMODORO),
            phase = runCatching { PomodoroPhase.valueOf(prefs.getString("phase", "WORK")!!) }.getOrDefault(PomodoroPhase.WORK),
            completedCycles = prefs.getInt("cycles", 0),
            workSeconds = prefs.getInt("workSec", 25 * 60),
            breakSeconds = prefs.getInt("breakSec", 5 * 60),
            plannedSeconds = prefs.getInt("plannedSec", 25 * 60),
            accumulatedSeconds = prefs.getInt("accumSec", 0),
            phaseStartedAtEpochMs = prefs.getLong("phaseStart", 0L),
            sessionStartedAtEpochMs = prefs.getLong("sessionStart", 0L),
            logicalStartEpochDay = prefs.getLong("logicalDay", dateProvider.today().toEpochDay()),
            ownerType = prefs.getString("ownerType", null)?.let { runCatching { EntityOwnerType.valueOf(it) }.getOrNull() },
            ownerId = prefs.getString("ownerId", null),
            ownerTitle = prefs.getString("ownerTitle", "Focus Session") ?: "Focus Session",
            projectId = prefs.getString("projectId", null),
        )
        val now = dateProvider.nowEpochMs()
        return FocusTimerUiState(
            snapshot = snap,
            displaySeconds = snap.remainingSeconds(now),
            elapsedSeconds = snap.currentElapsedSeconds(now),
        )
    }
}
