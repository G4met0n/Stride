package com.meatproxy.habittracker

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.meatproxy.habittracker.features.backup.worker.AutoBackupWorker
import com.meatproxy.habittracker.features.reminders.data.ReminderScheduler
import com.meatproxy.habittracker.features.updater.data.AppUpdateManager
import com.meatproxy.habittracker.features.widgets.receiver.WidgetMidnightRefreshReceiver
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class StrideApp : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var reminderScheduler: ReminderScheduler
    @Inject lateinit var appUpdateManager: AppUpdateManager

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        reminderScheduler.ensureNotificationChannels()
        AutoBackupWorker.schedule(this)
        WidgetMidnightRefreshReceiver.scheduleNextMidnight(this)
        appUpdateManager.cleanupOldApks()
    }
}
