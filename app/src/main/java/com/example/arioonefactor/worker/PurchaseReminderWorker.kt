package com.example.arioonefactor.worker

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.arioonefactor.MainActivity
import com.example.arioonefactor.R
import com.example.arioonefactor.domain.jalali.JalaliCalendar
import com.example.arioonefactor.repository.LedgerRepository
import com.example.arioonefactor.repository.ReminderRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject

/**
 * Daily due-reminder check (یادآور خرید). Plain [CoroutineWorker] resolving
 * its repository through a Hilt entry point — no extra Gradle artifact needed.
 * Runs once a day at 08:00 Tehran time (scheduled in NotificationHelper),
 * fully inside WorkManager's background limits (no exact alarms).
 */
class PurchaseReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface ReminderEntryPoint {
        fun reminderRepository(): ReminderRepository
    }

    @Inject
    lateinit var reminderRepository: ReminderRepository

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext, ReminderEntryPoint::class.java
        )
        val repo = entryPoint.reminderRepository()

        val today = JalaliCalendar.fromEpochMillis(
            System.currentTimeMillis(), LedgerRepository.TEHRAN_OFFSET_MILLIS
        )
        val todayDay = JalaliCalendar.toEpochDay(today)
        val due = repo.dueBetween(todayDay, todayDay)
        if (due.isEmpty()) return Result.success()

        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pending = PendingIntent.getActivity(
            applicationContext, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        due.forEachIndexed { index, reminder ->
            val items = ReminderRepository.decodeChecklist(reminder.checklistJson)
            val text = buildString {
                append(reminder.title)
                if (reminder.buyerName.isNotBlank()) append(" · ").append(reminder.buyerName)
                if (items.isNotEmpty()) append(" · ").append(items.size).append(" قلم در چک‌لیست")
            }
            val notification = NotificationCompat.Builder(applicationContext, "purchase_reminders")
                .setSmallIcon(R.drawable.sevda_combo)
                .setContentTitle("یادآور خرید سودا")
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pending)
                .setAutoCancel(true)
                .build()
            manager.notify(2000 + reminder.id, notification)
        }
        return Result.success()
    }
}
