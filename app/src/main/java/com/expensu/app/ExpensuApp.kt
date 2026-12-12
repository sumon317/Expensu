package com.expensu.app

import android.app.Application
import com.expensu.app.work.NotificationHelper
import com.expensu.app.work.RecurringReminderWorker
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class ExpensuApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
        RecurringReminderWorker.schedule(this)
    }
}
