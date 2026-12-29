package com.meatproxy.habittracker.features.reminders.data

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import com.meatproxy.habittracker.core.database.dao.ReminderDao
import com.meatproxy.habittracker.core.database.dao.TaskDao
import com.meatproxy.habittracker.core.database.toDomain
import com.meatproxy.habittracker.core.database.toEntity
import com.meatproxy.habittracker.core.datastore.UserPreferencesRepository
import com.meatproxy.habittracker.core.domain.model.EntityOwnerType
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitReminder
import com.meatproxy.habittracker.core.domain.model.ReminderUrgency
import com.meatproxy.habittracker.core.domain.model.TaskItem
import com.meatproxy.habittracker.features.reminders.domain.ReminderTimeCalculator
import com.meatproxy.habittracker.features.reminders.receiver.ReminderReceiver
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val reminderDao: ReminderDao,
    private val taskDao: TaskDao,
    private val preferencesRepository: UserPreferencesRepository,
) {
    private val alarmManager: AlarmManager
        get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun ensureNotificationChannels() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val silentChannel = NotificationChannel(
            CHANNEL_URGENCY_SILENT,
            "Silent Reminders",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Quiet notifications with no sound or vibration"
            enableVibration(false)
            setSound(null, null)
        }

        val habitChannel = NotificationChannel(
            CHANNEL_HABIT_REMINDERS,
            "Standard Reminders",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Scheduled reminders for habits and tasks (auto-silenced when completed)"
        }

        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val alarmAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val alarmChannel = NotificationChannel(
            CHANNEL_URGENCY_ALARM,
            "Persistent / Alarm Reminders",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "High-priority persistent alerts for critical habits and tasks"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 350, 150, 350)
            setSound(alarmSound, alarmAttrs)
        }

        val checkInChannel = NotificationChannel(
            CHANNEL_DAILY_CHECKIN,
            "Daily Check-In",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Global daily review reminder to check off remaining habits"
        }

        manager.createNotificationChannels(
            listOf(silentChannel, habitChannel, alarmChannel, checkInChannel),
        )
    }

    fun channelIdFor(urgency: ReminderUrgency): String = when (urgency) {
        ReminderUrgency.SILENT -> CHANNEL_URGENCY_SILENT
        ReminderUrgency.STANDARD -> CHANNEL_HABIT_REMINDERS
        ReminderUrgency.ALARM -> CHANNEL_URGENCY_ALARM
    }

    fun observeRemindersForHabit(habitId: String): Flow<List<HabitReminder>> =
        reminderDao.observeRemindersForHabit(habitId).map { list -> list.map { it.toDomain() } }

    suspend fun replaceRemindersForHabit(habitId: String, reminders: List<HabitReminder>) {
        val existing = reminderDao.observeRemindersForHabit(habitId).first()
        existing.forEach { cancelHabitReminderAlarm(it.id) }
        val keepIds = reminders.map { it.id }.toSet()
        existing.filter { it.id !in keepIds }.forEach { reminderDao.deleteReminder(it.id) }
        if (reminders.isNotEmpty()) {
            reminderDao.upsertReminders(reminders.map { it.copy(habitId = habitId).toEntity() })
            reminders.filter { it.isEnabled }.forEach { scheduleHabitReminder(it) }
        }
    }

    fun scheduleHabitReminder(reminder: HabitReminder, now: ZonedDateTime = ZonedDateTime.now()) {
        if (!reminder.isEnabled) {
            cancelHabitReminderAlarm(reminder.id)
            return
        }
        val triggerMs = ReminderTimeCalculator.nextTriggerEpochMs(
            minutesOfDay = reminder.minutesOfDay,
            daysMask = reminder.daysMask,
            now = now,
        ) ?: return

        val pendingIntent = buildHabitReminderIntent(reminder.id, reminder.habitId)
        scheduleExactOrFallback(triggerMs, pendingIntent)
    }

    fun cancelHabitReminderAlarm(reminderId: String) {
        val pendingIntent = buildHabitReminderIntent(reminderId, "")
        alarmManager.cancel(pendingIntent)
    }

    fun scheduleTaskReminder(task: TaskItem, now: ZonedDateTime = ZonedDateTime.now()) {
        val dueDay = task.dueEpochDay
        val dueMins = task.dueMinutesOfDay
        if (task.isDone || task.isArchived || dueDay == null || dueMins == null) {
            cancelTaskReminder(task.id)
            return
        }
        val clamped = dueMins.coerceIn(0, 23 * 60 + 59)
        val triggerZdt = ZonedDateTime.of(
            LocalDate.ofEpochDay(dueDay),
            LocalTime.of(clamped / 60, clamped % 60),
            now.zone,
        )
        if (!triggerZdt.isAfter(now)) return
        scheduleExactOrFallback(triggerZdt.toInstant().toEpochMilli(), buildTaskReminderIntent(task.id))
    }

    fun cancelTaskReminder(taskId: String) {
        alarmManager.cancel(buildTaskReminderIntent(taskId))
    }

    fun scheduleSnooze(
        ownerType: EntityOwnerType,
        ownerId: String,
        delayMinutes: Int = 15,
        nowMs: Long = System.currentTimeMillis(),
    ) {
        val triggerMs = nowMs + delayMinutes.coerceAtLeast(1) * 60_000L
        val pi = when (ownerType) {
            EntityOwnerType.HABIT -> buildHabitReminderIntent("snooze-$ownerId", ownerId)
            EntityOwnerType.TASK -> buildTaskReminderIntent(ownerId)
        }
        scheduleExactOrFallback(triggerMs, pi)
    }

    fun scheduleDailyCheckIn(enabled: Boolean, minutesOfDay: Int, now: ZonedDateTime = ZonedDateTime.now()) {
        val pendingIntent = buildDailyCheckInIntent()
        if (!enabled) {
            alarmManager.cancel(pendingIntent)
            return
        }
        val triggerMs = ReminderTimeCalculator.nextTriggerEpochMs(
            minutesOfDay = minutesOfDay,
            daysMask = Habit.ALL_DAYS_MASK,
            now = now,
        ) ?: return
        scheduleExactOrFallback(triggerMs, pendingIntent)
    }

    suspend fun rescheduleAll() {
        ensureNotificationChannels()
        val now = ZonedDateTime.now()
        reminderDao.getEnabledReminders().forEach { entity ->
            scheduleHabitReminder(entity.toDomain(), now)
        }
        taskDao.getAllTasks().forEach { entity ->
            scheduleTaskReminder(entity.toDomain(), now)
        }
        val prefs = preferencesRepository.preferences.first()
        scheduleDailyCheckIn(prefs.dailyCheckInReminderEnabled, prefs.dailyCheckInMinutesOfDay, now)
    }

    private fun scheduleExactOrFallback(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    private fun buildHabitReminderIntent(reminderId: String, habitId: String): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_HABIT_REMINDER
            putExtra(EXTRA_REMINDER_ID, reminderId)
            putExtra(EXTRA_HABIT_ID, habitId)
        }
        return PendingIntent.getBroadcast(
            context,
            reminderId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun buildTaskReminderIntent(taskId: String): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_TASK_REMINDER
            putExtra(EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getBroadcast(
            context,
            ("task-$taskId").hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun buildDailyCheckInIntent(): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_DAILY_CHECKIN
        }
        return PendingIntent.getBroadcast(
            context,
            DAILY_CHECKIN_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val CHANNEL_URGENCY_SILENT = "stride_reminders_silent"
        const val CHANNEL_HABIT_REMINDERS = "stride_habit_reminders"
        const val CHANNEL_URGENCY_ALARM = "stride_reminders_alarm"
        const val CHANNEL_DAILY_CHECKIN = "stride_daily_checkin"

        const val ACTION_HABIT_REMINDER = "com.meatproxy.habittracker.ACTION_HABIT_REMINDER"
        const val ACTION_TASK_REMINDER = "com.meatproxy.habittracker.ACTION_TASK_REMINDER"
        const val ACTION_DAILY_CHECKIN = "com.meatproxy.habittracker.ACTION_DAILY_CHECKIN"

        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_HABIT_ID = "extra_habit_id"
        const val EXTRA_TASK_ID = "extra_task_id"
        private const val DAILY_CHECKIN_REQUEST_CODE = 900_001
    }
}
