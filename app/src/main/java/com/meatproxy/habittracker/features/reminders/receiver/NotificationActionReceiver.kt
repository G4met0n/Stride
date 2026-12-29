package com.meatproxy.habittracker.features.reminders.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.meatproxy.habittracker.core.domain.model.EntityOwnerType
import com.meatproxy.habittracker.core.domain.model.FocusMode
import com.meatproxy.habittracker.core.domain.time.DateProvider
import com.meatproxy.habittracker.features.focus.service.FocusTimerController
import com.meatproxy.habittracker.features.habits.data.HabitRepository
import com.meatproxy.habittracker.features.reminders.data.ReminderScheduler
import com.meatproxy.habittracker.features.tasks.data.TaskRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Handles inline notification actions: Complete, +1, Start Timer, and Snooze 15m.
 */
@AndroidEntryPoint
class NotificationActionReceiver : BroadcastReceiver() {

    @Inject lateinit var habitRepository: HabitRepository
    @Inject lateinit var taskRepository: TaskRepository
    @Inject lateinit var reminderScheduler: ReminderScheduler
    @Inject lateinit var focusTimerController: FocusTimerController
    @Inject lateinit var dateProvider: DateProvider

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0)
        val ownerId = intent.getStringExtra(EXTRA_OWNER_ID)
        val ownerTypeName = intent.getStringExtra(EXTRA_OWNER_TYPE)
        val ownerType = ownerTypeName?.let { runCatching { EntityOwnerType.valueOf(it) }.getOrNull() }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (ownerId.isNullOrBlank()) return@launch
                val todayEpoch = dateProvider.today().toEpochDay()

                when (intent.action) {
                    ACTION_COMPLETE_HABIT -> {
                        val habit = habitRepository.getHabitById(ownerId) ?: return@launch
                        habitRepository.toggleOrIncrement(habit, todayEpoch)
                    }

                    ACTION_INCREMENT_HABIT -> {
                        habitRepository.addNumericDelta(ownerId, todayEpoch, 1.0)
                    }

                    ACTION_COMPLETE_TASK -> {
                        val task = taskRepository.observeActiveTasks().first().firstOrNull { it.id == ownerId }
                        if (task != null && !task.isDone) {
                            taskRepository.toggleCompleted(task)
                        }
                    }

                    ACTION_START_TIMER -> {
                        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Focus Session"
                        focusTimerController.startSession(
                            mode = FocusMode.POMODORO,
                            plannedSeconds = 25 * 60,
                            ownerType = ownerType,
                            ownerId = ownerId,
                            ownerTitle = title,
                        )
                    }

                    ACTION_SNOOZE_15M -> {
                        if (ownerType != null) {
                            reminderScheduler.scheduleSnooze(ownerType, ownerId, delayMinutes = 15)
                        }
                    }
                }
                if (notificationId != 0) {
                    NotificationManagerCompat.from(context).cancel(notificationId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_COMPLETE_HABIT = "com.meatproxy.habittracker.notif.COMPLETE_HABIT"
        const val ACTION_INCREMENT_HABIT = "com.meatproxy.habittracker.notif.INCREMENT_HABIT"
        const val ACTION_COMPLETE_TASK = "com.meatproxy.habittracker.notif.COMPLETE_TASK"
        const val ACTION_START_TIMER = "com.meatproxy.habittracker.notif.START_TIMER"
        const val ACTION_SNOOZE_15M = "com.meatproxy.habittracker.notif.SNOOZE_15M"

        const val EXTRA_NOTIFICATION_ID = "extra_notif_id"
        const val EXTRA_OWNER_ID = "extra_owner_id"
        const val EXTRA_OWNER_TYPE = "extra_owner_type"
        const val EXTRA_TITLE = "extra_title"
    }
}
