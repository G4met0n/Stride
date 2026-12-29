package com.meatproxy.habittracker.features.widgets.receiver

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper
import com.meatproxy.habittracker.features.widgets.domain.WidgetMidnightCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.ZonedDateTime

/**
 * Refreshes all Glance widgets reliably right after local midnight (00:00:05)
 * and reschedules itself for the following midnight.
 */
class WidgetMidnightRefreshReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                WidgetUpdateHelper.refreshAllWidgets(context)
                scheduleNextMidnight(context)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val ACTION_MIDNIGHT_REFRESH = "com.meatproxy.habittracker.ACTION_WIDGET_MIDNIGHT_REFRESH"
        private const val REQUEST_CODE = 900_777

        fun scheduleNextMidnight(
            context: Context,
            now: ZonedDateTime = ZonedDateTime.now(),
            rolloverHour: Int = com.meatproxy.habittracker.core.datastore.UserPreferencesRepository.readRolloverHourSync(context),
        ) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val triggerMs = WidgetMidnightCalculator.nextMidnightEpochMs(now, rolloverHour)
            val intent = Intent(context, WidgetMidnightRefreshReceiver::class.java).apply {
                action = ACTION_MIDNIGHT_REFRESH
            }
            val pi = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC, triggerMs, pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC, triggerMs, pi)
            }
        }
    }
}
