package com.meatproxy.habittracker.features.reminders.receiver

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.meatproxy.habittracker.MainActivity
import com.meatproxy.habittracker.R
import com.meatproxy.habittracker.core.database.dao.HabitCompletionDao
import com.meatproxy.habittracker.core.database.dao.HabitDao
import com.meatproxy.habittracker.core.database.dao.ReminderDao
import com.meatproxy.habittracker.core.database.dao.TaskDao
import com.meatproxy.habittracker.core.database.toDomain
import com.meatproxy.habittracker.core.datastore.UserPreferencesRepository
import com.meatproxy.habittracker.core.domain.engine.ScheduleEngine
import com.meatproxy.habittracker.core.domain.model.EntityOwnerType
import com.meatproxy.habittracker.core.domain.model.HabitType
import com.meatproxy.habittracker.core.domain.model.ReminderUrgency
import com.meatproxy.habittracker.core.domain.time.DateProvider
import com.meatproxy.habittracker.features.reminders.data.ReminderScheduler
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Handles firing of per-habit reminders, per-task reminders, and the global Daily Check-In reminder.
 * Supports per-item urgency (Silent / Standard / Persistent Alarm), inline actions (Complete, +1,
 * Start Timer, Snooze 15m), and discreet lock-screen redaction.
 */
@AndroidEntryPoint
class ReminderReceiver : BroadcastReceiver() {

    @Inject lateinit var habitDao: HabitDao
    @Inject lateinit var completionDao: HabitCompletionDao
    @Inject lateinit var reminderDao: ReminderDao
    @Inject lateinit var taskDao: TaskDao
    @Inject lateinit var preferencesRepository: UserPreferencesRepository
    @Inject lateinit var reminderScheduler: ReminderScheduler
    @Inject lateinit var dateProvider: DateProvider

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                reminderScheduler.ensureNotificationChannels()
                when (intent.action) {
                    ReminderScheduler.ACTION_HABIT_REMINDER -> {
                        val reminderId = intent.getStringExtra(ReminderScheduler.EXTRA_REMINDER_ID) ?: return@launch
                        val habitId = intent.getStringExtra(ReminderScheduler.EXTRA_HABIT_ID) ?: return@launch
                        handleHabitReminder(context, reminderId, habitId)
                    }
                    ReminderScheduler.ACTION_TASK_REMINDER -> {
                        val taskId = intent.getStringExtra(ReminderScheduler.EXTRA_TASK_ID) ?: return@launch
                        handleTaskReminder(context, taskId)
                    }
                    ReminderScheduler.ACTION_DAILY_CHECKIN -> {
                        handleDailyCheckIn(context)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handleHabitReminder(context: Context, reminderId: String, habitId: String) {
        val reminder = reminderDao.getAllReminders().firstOrNull { it.id == reminderId }?.toDomain()
        if (reminder != null && reminder.isEnabled) {
            reminderScheduler.scheduleHabitReminder(reminder)
        }

        val habit = habitDao.getHabitById(habitId)?.toDomain() ?: return
        val today = dateProvider.today()
        val prefs = preferencesRepository.preferences.first()
        val completions = completionDao.observeCompletionsForHabit(habitId).first().map { it.toDomain() }
        val byDay = completions.associateBy { it.epochDay }

        if (ScheduleEngine.shouldSuppressReminder(habit, today, byDay, prefs.firstDayOfWeek)) {
            return
        }

        val notifId = reminderId.hashCode()
        val isCounted = habit.type == HabitType.COUNTED
        val actions = listOf(
            actionIntent(
                context = context,
                requestCode = notifId + 1,
                action = if (isCounted) NotificationActionReceiver.ACTION_INCREMENT_HABIT else NotificationActionReceiver.ACTION_COMPLETE_HABIT,
                label = if (isCounted) "+1" else "Complete",
                notifId = notifId,
                ownerType = EntityOwnerType.HABIT,
                ownerId = habit.id,
                title = habit.name,
            ),
            actionIntent(
                context = context,
                requestCode = notifId + 2,
                action = NotificationActionReceiver.ACTION_START_TIMER,
                label = "Start Timer",
                notifId = notifId,
                ownerType = EntityOwnerType.HABIT,
                ownerId = habit.id,
                title = habit.name,
            ),
            actionIntent(
                context = context,
                requestCode = notifId + 3,
                action = NotificationActionReceiver.ACTION_SNOOZE_15M,
                label = "Snooze 15m",
                notifId = notifId,
                ownerType = EntityOwnerType.HABIT,
                ownerId = habit.id,
                title = habit.name,
            ),
        )

        postNotification(
            context = context,
            channelId = reminderScheduler.channelIdFor(habit.reminderUrgency),
            notificationId = notifId,
            title = habit.name,
            body = reminder?.customMessage?.takeIf { it.isNotBlank() }
                ?: habit.description.takeIf { it.isNotBlank() }
                ?: "Scheduled habit reminder",
            urgency = habit.reminderUrgency,
            discreet = prefs.discreetNotifications,
            actions = actions,
        )
    }

    private suspend fun handleTaskReminder(context: Context, taskId: String) {
        val task = taskDao.getTaskById(taskId)?.toDomain() ?: return
        if (task.isDone || task.isArchived) return
        val prefs = preferencesRepository.preferences.first()
        val notifId = ("task-$taskId").hashCode()

        val actions = listOf(
            actionIntent(
                context = context,
                requestCode = notifId + 1,
                action = NotificationActionReceiver.ACTION_COMPLETE_TASK,
                label = "Complete",
                notifId = notifId,
                ownerType = EntityOwnerType.TASK,
                ownerId = task.id,
                title = task.title,
            ),
            actionIntent(
                context = context,
                requestCode = notifId + 2,
                action = NotificationActionReceiver.ACTION_START_TIMER,
                label = "Start Timer",
                notifId = notifId,
                ownerType = EntityOwnerType.TASK,
                ownerId = task.id,
                title = task.title,
            ),
            actionIntent(
                context = context,
                requestCode = notifId + 3,
                action = NotificationActionReceiver.ACTION_SNOOZE_15M,
                label = "Snooze 15m",
                notifId = notifId,
                ownerType = EntityOwnerType.TASK,
                ownerId = task.id,
                title = task.title,
            ),
        )

        postNotification(
            context = context,
            channelId = reminderScheduler.channelIdFor(task.reminderUrgency),
            notificationId = notifId,
            title = task.title,
            body = task.notes.takeIf { it.isNotBlank() } ?: "Scheduled task due now",
            urgency = task.reminderUrgency,
            discreet = prefs.discreetNotifications,
            actions = actions,
        )
    }

    private suspend fun handleDailyCheckIn(context: Context) {
        val prefs = preferencesRepository.preferences.first()
        if (prefs.dailyCheckInReminderEnabled) {
            reminderScheduler.scheduleDailyCheckIn(true, prefs.dailyCheckInMinutesOfDay)
        } else {
            return
        }

        val today = dateProvider.today()
        val activeHabits = habitDao.observeActiveHabits().first().map { it.toDomain() }
        val allCompletions = completionDao.observeCompletionsInRange(
            today.minusDays(31).toEpochDay(),
            today.toEpochDay(),
        ).first().map { it.toDomain() }.groupBy { it.habitId }

        val remainingCount = activeHabits.count { habit ->
            val byDay = allCompletions[habit.id].orEmpty().associateBy { it.epochDay }
            !ScheduleEngine.shouldSuppressReminder(habit, today, byDay, prefs.firstDayOfWeek)
        }
        if (remainingCount <= 0) return

        postNotification(
            context = context,
            channelId = ReminderScheduler.CHANNEL_DAILY_CHECKIN,
            notificationId = 900_001,
            title = "Daily Check-In",
            body = "You have $remainingCount habit${if (remainingCount == 1) "" else "s"} left to check off today.",
            urgency = ReminderUrgency.STANDARD,
            discreet = prefs.discreetNotifications,
            actions = emptyList(),
        )
    }

    private fun actionIntent(
        context: Context,
        requestCode: Int,
        action: String,
        label: String,
        notifId: Int,
        ownerType: EntityOwnerType,
        ownerId: String,
        title: String,
    ): NotificationCompat.Action {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            this.action = action
            putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notifId)
            putExtra(NotificationActionReceiver.EXTRA_OWNER_ID, ownerId)
            putExtra(NotificationActionReceiver.EXTRA_OWNER_TYPE, ownerType.name)
            putExtra(NotificationActionReceiver.EXTRA_TITLE, title)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Action.Builder(0, label, pi).build()
    }

    private fun postNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String,
        urgency: ReminderUrgency,
        discreet: Boolean,
        actions: List<NotificationCompat.Action>,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(urgency != ReminderUrgency.ALARM)
            .setOngoing(urgency == ReminderUrgency.ALARM)
            .setContentIntent(contentIntent)
            .setPriority(
                when (urgency) {
                    ReminderUrgency.SILENT -> NotificationCompat.PRIORITY_LOW
                    ReminderUrgency.STANDARD -> NotificationCompat.PRIORITY_DEFAULT
                    ReminderUrgency.ALARM -> NotificationCompat.PRIORITY_MAX
                },
            )
            .setCategory(
                if (urgency == ReminderUrgency.ALARM) NotificationCompat.CATEGORY_ALARM
                else NotificationCompat.CATEGORY_REMINDER,
            )

        if (discreet) {
            val publicVersion = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Stride")
                .setContentText("Scheduled reminder")
                .build()
            builder.setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPublicVersion(publicVersion)
        }

        actions.forEach { builder.addAction(it) }

        NotificationManagerCompat.from(context).notify(notificationId, builder.build())
    }
}

/**
 * Reschedules all reminders after device reboot, timezone change, clock change, or app update.
 */
@AndroidEntryPoint
class ReminderRescheduleReceiver : BroadcastReceiver() {

    @Inject lateinit var reminderScheduler: ReminderScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                reminderScheduler.rescheduleAll()
                com.meatproxy.habittracker.features.widgets.receiver.WidgetMidnightRefreshReceiver
                    .scheduleNextMidnight(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
