package com.meatproxy.habittracker.features.focus.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.meatproxy.habittracker.MainActivity
import com.meatproxy.habittracker.R
import com.meatproxy.habittracker.core.domain.model.FocusMode
import com.meatproxy.habittracker.features.focus.domain.PomodoroPhase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class FocusTimerService : Service() {

    @Inject
    lateinit var controller: FocusTimerController

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var collectorJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureChannel()
        when (intent?.action) {
            ACTION_TOGGLE_PAUSE -> controller.togglePauseResume()
            ACTION_STOP_AND_SAVE -> {
                controller.stopAndSave()
                stopSelf()
                return START_NOT_STICKY
            }
        }

        val current = controller.uiState.value
        if (!current.isActive) {
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(NOTIFICATION_ID, buildNotification(current))

        if (collectorJob == null) {
            collectorJob = serviceScope.launch {
                controller.uiState.collectLatest { state ->
                    if (!state.isActive) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    } else {
                        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                        nm.notify(NOTIFICATION_ID, buildNotification(state))
                    }
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Focus Timer",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Active Pomodoro, countdown, or stopwatch session"
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(state: FocusTimerUiState): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPi = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val pausePi = PendingIntent.getService(
            this,
            1,
            Intent(this, FocusTimerService::class.java).apply { action = ACTION_TOGGLE_PAUSE },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopPi = PendingIntent.getService(
            this,
            2,
            Intent(this, FocusTimerService::class.java).apply { action = ACTION_STOP_AND_SAVE },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val phaseLabel = when {
            state.snapshot.mode == FocusMode.POMODORO && state.snapshot.phase == PomodoroPhase.BREAK -> "Break"
            state.snapshot.mode == FocusMode.POMODORO -> "Pomodoro"
            state.snapshot.mode == FocusMode.COUNTDOWN -> "Countdown"
            else -> "Stopwatch"
        }
        val statusSuffix = if (state.isRunning) "" else " (Paused)"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("${state.snapshot.ownerTitle} · ${state.formattedTime}")
            .setContentText("$phaseLabel$statusSuffix")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPi)
            .addAction(0, if (state.isRunning) "Pause" else "Resume", pausePi)
            .addAction(0, "Finish & Log", stopPi)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "stride_focus_timer"
        const val NOTIFICATION_ID = 4401
        const val ACTION_SYNC = "com.meatproxy.habittracker.focus.ACTION_SYNC"
        const val ACTION_TOGGLE_PAUSE = "com.meatproxy.habittracker.focus.ACTION_TOGGLE_PAUSE"
        const val ACTION_STOP_AND_SAVE = "com.meatproxy.habittracker.focus.ACTION_STOP_AND_SAVE"
    }
}
