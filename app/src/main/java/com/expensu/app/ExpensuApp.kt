package com.expensu.app

import android.app.Application
import com.expensu.app.work.RecurringWorker
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class ExpensuApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // P2: daily recurring posting + catch-up run on every app start.
        RecurringWorker.schedulePeriodic(this)
        RecurringWorker.runOnce(this)
    }
}
