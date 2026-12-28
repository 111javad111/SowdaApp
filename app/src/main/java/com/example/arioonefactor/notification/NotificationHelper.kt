package com.example.arioonefactor.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.arioonefactor.worker.MotivationWorker
import java.util.Calendar
import java.util.concurrent.TimeUnit

@RequiresApi(Build.VERSION_CODES.O)
fun createChannel(context: Context) {

    val channel = NotificationChannel(
        "motivation_channel",
        "Motivation Notification",
        NotificationManager.IMPORTANCE_DEFAULT
    )

    val manager =
        context.getSystemService(Context.NOTIFICATION_SERVICE)
                as NotificationManager

    manager.createNotificationChannel(channel)
}


fun scheduleDailyMotivation(context: Context) {

    val now = Calendar.getInstance()

    val target = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 8)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
    }

    if (target.before(now)) {
        target.add(Calendar.DAY_OF_YEAR, 1)
    }

    val delay = target.timeInMillis - now.timeInMillis

    val request =
        PeriodicWorkRequestBuilder<MotivationWorker>(
            1, TimeUnit.DAYS
        )
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .build()

    WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        "daily_motivation",
        ExistingPeriodicWorkPolicy.UPDATE,
        request
    )
}


fun cancelDailyMotivation(context: Context) {
    WorkManager.getInstance(context)
        .cancelUniqueWork("daily_motivation")
}

// ── Purchase reminders (یادآور خرید) ─────────────────────────────────────────

fun createReminderChannel(context: Context) {
    if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O) return
    val channel = NotificationChannel(
        "purchase_reminders",
        "یادآور خرید",
        NotificationManager.IMPORTANCE_HIGH
    )
    val manager =
        context.getSystemService(Context.NOTIFICATION_SERVICE)
                as NotificationManager
    manager.createNotificationChannel(channel)
}

fun schedulePurchaseReminders(context: Context) {
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 8)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
    }
    if (target.before(now)) {
        target.add(Calendar.DAY_OF_YEAR, 1)
    }
    val delay = target.timeInMillis - now.timeInMillis
    val request =
        PeriodicWorkRequestBuilder<com.example.arioonefactor.worker.PurchaseReminderWorker>(
            1, TimeUnit.DAYS
        )
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .build()
    WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        "purchase_reminders_daily",
        ExistingPeriodicWorkPolicy.UPDATE,
        request
    )
}

fun cancelPurchaseReminders(context: Context) {
    WorkManager.getInstance(context)
        .cancelUniqueWork("purchase_reminders_daily")
}
