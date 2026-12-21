package com.example.fridgefriend.data.settings

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.fridgefriend.ExpiryNotificationWorker
import com.example.fridgefriend.R
import com.example.fridgefriend.domain.settings.ExpiryReminderScheduler
import java.util.concurrent.TimeUnit

class WorkManagerExpiryReminderScheduler(context: Context) : ExpiryReminderScheduler {
    private val appContext = context.applicationContext

    override fun schedule() {
        val work = PeriodicWorkRequestBuilder<ExpiryNotificationWorker>(
            24,
            TimeUnit.HOURS
        ).build()
        WorkManager.getInstance(appContext).enqueueUniquePeriodicWork(
            appContext.getString(R.string.expiry_work_name),
            ExistingPeriodicWorkPolicy.UPDATE,
            work
        )
    }

    override fun cancel() {
        WorkManager.getInstance(appContext)
            .cancelUniqueWork(appContext.getString(R.string.expiry_work_name))
    }
}
