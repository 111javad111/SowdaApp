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
