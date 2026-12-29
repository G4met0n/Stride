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
import com.meatproxy.habittracker.core.database.dao.HabitCompletionDao
import com.meatproxy.habittracker.core.database.dao.HabitDao
import com.meatproxy.habittracker.core.database.dao.ReminderDao
import com.meatproxy.habittracker.core.database.toDomain
import com.meatproxy.habittracker.core.datastore.UserPreferencesRepository
import com.meatproxy.habittracker.core.domain.engine.ScheduleEngine
import com.meatproxy.habittracker.core.domain.time.DateProvider
import com.meatproxy.habittracker.features.reminders.data.ReminderScheduler
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Handles firing of per-habit reminders and the global Daily Check-In review reminder.
 * Automatically silences a habit's notification if already completed today or on a Free/Rest day.
 */
@AndroidEntryPoint
class ReminderReceiver : BroadcastReceiver() {

    @Inject lateinit var habitDao: HabitDao
    @Inject lateinit var completionDao: HabitCompletionDao
    @Inject lateinit var reminderDao: ReminderDao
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
        val reminder = reminderDao.getAllReminders().firstOrNull { it.id == reminderId }?.toDomain() ?: return
        // Immediately schedule the next occurrence
        if (reminder.isEnabled) {
            reminderScheduler.scheduleHabitReminder(reminder)
        }

        val habit = habitDao.getHabitById(habitId)?.toDomain() ?: return
        val today = dateProvider.today()
        val prefs = preferencesRepository.preferences.first()
        val completions = completionDao.observeCompletionsForHabit(habitId).first().map { it.toDomain() }
        val byDay = completions.associateBy { it.epochDay }

        // Auto-silence if already completed today, archived, or free/rest day!
        if (ScheduleEngine.shouldSuppressReminder(habit, today, byDay, prefs.firstDayOfWeek)) {
            return
        }

        postNotification(
            context = context,
            channelId = ReminderScheduler.CHANNEL_HABIT_REMINDERS,
            notificationId = reminderId.hashCode(),
            title = habit.name,
            body = reminder.customMessage?.takeIf { it.isNotBlank() }
                ?: habit.description.takeIf { it.isNotBlank() }
                ?: "Time to check off your habit!",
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
        )
    }

    private fun postNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String,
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

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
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
