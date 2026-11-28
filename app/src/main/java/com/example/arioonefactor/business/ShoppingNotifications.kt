package com.example.arioonefactor.business

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import com.example.arioonefactor.MainActivity
import com.example.arioonefactor.utils.BackupDatabaseAccess
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.*
import java.util.concurrent.TimeUnit

private const val CHANNEL = "sowda-shopping"
internal fun businessDb(context: Context) = EntryPointAccessors.fromApplication(context.applicationContext, BackupDatabaseAccess::class.java).database()
fun canShowShoppingNotifications(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
    if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
    if (Build.VERSION.SDK_INT >= 26) {
        val channel = (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).getNotificationChannel(CHANNEL)
        if (channel != null && channel.importance == NotificationManager.IMPORTANCE_NONE) return false
    }
    return true
}

fun scheduleShoppingReminder(context: Context, reminder: ShoppingReminder) {
    if (reminder.done || reminder.notifiedAt == reminder.dueAt) return
    val request = OneTimeWorkRequestBuilder<ShoppingReminderWorker>()
        .setInputData(workDataOf("id" to reminder.id, "due" to reminder.dueAt))
        .setInitialDelay((reminder.dueAt - System.currentTimeMillis()).coerceAtLeast(0), TimeUnit.MILLISECONDS)
        .addTag("shopping-${reminder.id}").addTag("sowda-shopping-reminders").build()
    WorkManager.getInstance(context).enqueueUniqueWork("shopping-${reminder.id}-${reminder.dueAt}", ExistingWorkPolicy.KEEP, request)
}

fun cancelShoppingReminder(context: Context, id: String) {
    WorkManager.getInstance(context).cancelAllWorkByTag("shopping-$id").result.get()
    NotificationManagerCompat.from(context).cancel(id.hashCode())
}

/** WorkManager survives reboot. Android may delay delivery under battery restrictions. */
class ShoppingReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val id = inputData.getString("id") ?: return@withContext Result.failure()
            val dao = businessDb(applicationContext).businessWorkDao()
            val reminder = dao.reminder(id) ?: return@withContext Result.success()
            val expected = inputData.getLong("due", 0)
            if (reminder.done || reminder.dueAt != expected) return@withContext Result.success()
            if (!canShowShoppingNotifications(applicationContext)) return@withContext Result.retry()
            if (dao.claim(id, expected) == 0) return@withContext Result.success()
            val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(NotificationChannel(CHANNEL, "یادآور خرید", NotificationManager.IMPORTANCE_HIGH))
            val open = Intent(applicationContext, MainActivity::class.java).setData(Uri.parse("sowda://reminders/$id"))
            val pending = PendingIntent.getActivity(applicationContext, id.hashCode(), open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            fun action(name: String) = PendingIntent.getBroadcast(applicationContext, (id + name).hashCode(),
                Intent(applicationContext, ShoppingReminderAction::class.java).setAction(name).putExtra("id", id),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val notification = NotificationCompat.Builder(applicationContext, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle("وقت خرید سفارش مشتری است")
                .setContentText(reminder.title).setStyle(NotificationCompat.BigTextStyle().bigText("${reminder.title}\n${reminder.customer}\n${reminder.items}"))
                .setContentIntent(pending).setAutoCancel(true)
                .addAction(0, "مشاهده لیست", pending)
                .addAction(0, "تعویق ۳۰ دقیقه", action("snooze"))
                .addAction(0, "خرید انجام شد", action("done")).build()
            manager.notify(id.hashCode(), notification)
            val next = nextShoppingDay(System.currentTimeMillis(), reminder.weekdays.split(',').mapNotNull { it.toIntOrNull() }.toSet(), reminder.hour, reminder.minute)
            if (next != null) {
                val updated = reminder.copy(dueAt = next, notifiedAt = expected)
                // Never overwrite an edit, snooze, deletion or completion racing with delivery.
                if (dao.advance(id, expected, next) == 1) scheduleShoppingReminder(applicationContext, updated)
            }
            Result.success()
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { Result.retry() }
    }
}

class ShoppingReminderAction : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra("id") ?: return
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val dao = businessDb(context).businessWorkDao()
                dao.reminder(id)?.let { old ->
                    cancelShoppingReminder(context, id)
                    val updated = if (intent.action == "done") old.copy(done = true)
                        else old.copy(dueAt = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(30), notifiedAt = 0)
                    dao.save(updated)
                    if (!updated.done) scheduleShoppingReminder(context, updated)
                }
            } finally { pending.finish() }
        }
    }
}
