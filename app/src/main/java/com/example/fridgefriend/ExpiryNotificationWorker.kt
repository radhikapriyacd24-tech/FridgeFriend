package com.example.fridgefriend

import com.example.fridgefriend.data.account.UserSessionStore
import com.example.fridgefriend.data.food.FoodDatabase
import com.example.fridgefriend.data.settings.AppSettingsStore
import com.example.fridgefriend.domain.expiry.ExpiryStatus
import com.example.fridgefriend.domain.expiry.ExpiryStatusClassifier
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ExpiryNotificationWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {

        return try {

            if (!AppSettingsStore(applicationContext).read().expiryRemindersEnabled) {
                return Result.success()
            }

            // Check notification permission
            if (
                Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(
                    applicationContext,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return Result.success()
            }

            val database =
                FoodDatabase.getDatabase(applicationContext)
            val ownerEmail = UserSessionStore(applicationContext).activeEmail()
                ?: return Result.success()

            val foodItems = withContext(Dispatchers.IO) {
                database.foodDao().getFoodForAccount(ownerEmail)
            }

            createNotificationChannel()

            for (food in foodItems) {

                val reminderStore = ExpiryReminderStore(applicationContext)

                if (
                    ExpiryStatusClassifier.classify(food.expiryDate) == ExpiryStatus.EXPIRING_SOON &&
                    !reminderStore.wasSent(food.id, food.expiryDate)
                ) {

                    val notification =
                        NotificationCompat.Builder(
                            applicationContext,
                            applicationContext.getString(R.string.expiry_channel_id)
                        )
                            .setSmallIcon(
                                android.R.drawable.ic_dialog_info
                            )
                            .setContentTitle(applicationContext.getString(R.string.notification_title))
                            .setContentText(
                                "${food.foodName} is expiring soon!"
                            )
                            .setStyle(
                                NotificationCompat.BigTextStyle()
                                    .bigText(
                                        applicationContext.getString(
                                            R.string.notification_message,
                                            food.foodName,
                                            food.expiryDate
                                        )
                                    )
                            )
                            .setPriority(
                                NotificationCompat.PRIORITY_DEFAULT
                            )
                            .setAutoCancel(true)
                            .build()

                    try {
                        NotificationManagerCompat
                            .from(applicationContext)
                            .notify(food.id, notification)
                        reminderStore.markSent(food.id, food.expiryDate)

                    } catch (e: SecurityException) {
                        // Permission is unavailable.
                    }
                }
            }

            Result.success()

        } catch (e: Exception) {
            Result.retry()
        }
    }

    private fun createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                applicationContext.getString(R.string.expiry_channel_id),
                applicationContext.getString(R.string.notification_channel),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description =
                    applicationContext.getString(R.string.notification_channel_description)
            }

            val manager =
                applicationContext.getSystemService(
                    Context.NOTIFICATION_SERVICE
                ) as NotificationManager

            manager.createNotificationChannel(channel)
        }
    }
}
