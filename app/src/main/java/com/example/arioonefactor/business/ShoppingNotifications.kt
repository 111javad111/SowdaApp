package com.example.arioonefactor.business

import android.Manifest
import android.app.AlarmManager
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
import kotlinx.coroutines.flow.first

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

fun canScheduleExactShoppingAlarms(context: Context): Boolean =
    Build.VERSION.SDK_INT < 31 || (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms()

private fun alarmIntent(context: Context, id: String): Intent = Intent(context, ShoppingAlarmReceiver::class.java)
    .setAction("com.example.arioonefactor.SHOPPING_ALARM")
    .setData(Uri.parse("sowda://shopping-alarm/$id"))

fun scheduleShoppingReminder(context: Context, reminder: ShoppingReminder) {
    if (reminder.done || reminder.notifiedAt == reminder.dueAt) return
    // Backup delivery survives reboot and permission revocation. Both paths use the same atomic claim.
    val request = OneTimeWorkRequestBuilder<ShoppingReminderWorker>()
        .setInputData(workDataOf("id" to reminder.id, "due" to reminder.dueAt))
        .setInitialDelay((reminder.dueAt - System.currentTimeMillis()).coerceAtLeast(0), TimeUnit.MILLISECONDS)
        .addTag("shopping-${reminder.id}").addTag("sowda-shopping-reminders").build()
    WorkManager.getInstance(context).enqueueUniqueWork("shopping-${reminder.id}-${reminder.dueAt}", ExistingWorkPolicy.KEEP, request)
    val pending = PendingIntent.getBroadcast(context, 0,
        alarmIntent(context, reminder.id).putExtra("id", reminder.id).putExtra("due", reminder.dueAt),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    val alarms = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val trigger = reminder.dueAt.coerceAtLeast(System.currentTimeMillis() + 500)
    try {
        if (canScheduleExactShoppingAlarms(context)) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
    } catch (_: SecurityException) {
        // Permission may change between the check and registration; keep an inexact fallback.
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
    }
}

fun cancelShoppingReminder(context: Context, id: String) {
    PendingIntent.getBroadcast(context, 0, alarmIntent(context, id), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)?.let {
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(it)
        it.cancel()
    }
    WorkManager.getInstance(context).cancelAllWorkByTag("shopping-$id").result.get()
    NotificationManagerCompat.from(context).cancel(id.hashCode())
}

/** System wakes the process even after a normal task swipe. Force-stop is controlled by Android. */
class ShoppingAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra("id") ?: return
        val due = intent.getLongExtra("due", 0)
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try { deliverShoppingReminder(context.applicationContext, id, due) }
            catch (_: Exception) { /* Durable WorkManager backup retries failures. */ }
            finally { pending.finish() }
        }
    }
}

class ShoppingRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                businessDb(context).businessWorkDao().reminders().first().filter { !it.done }.forEach {
                    scheduleShoppingReminder(context, it)
                }
            } finally { pending.finish() }
        }
    }
}

/** Alarm and fallback share delivery; a conditional database update prevents duplicate alerts. */
internal suspend fun deliverShoppingReminder(context: Context, id: String, expected: Long): Boolean {
            val dao = businessDb(context).businessWorkDao()
            val reminder = dao.reminder(id) ?: return true
            if (reminder.done || reminder.dueAt != expected) return true
            if (expected > System.currentTimeMillis()) return false
            if (!canShowShoppingNotifications(context)) return false
            if (dao.claim(id, expected) == 0) return true
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(NotificationChannel(CHANNEL, "یادآور خرید", NotificationManager.IMPORTANCE_HIGH))
            val open = Intent(context, MainActivity::class.java).setData(Uri.parse("sowda://reminders/$id"))
            val pending = PendingIntent.getActivity(context, id.hashCode(), open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            fun action(name: String) = PendingIntent.getBroadcast(context, (id + name).hashCode(),
                Intent(context, ShoppingReminderAction::class.java).setAction(name).setData(Uri.parse("sowda://shopping-action/$id/$expected/$name")).putExtra("id", id).putExtra("due", expected),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val notification = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle("وقت خرید سفارش مشتری است")
                .setContentText(reminder.title).setStyle(NotificationCompat.BigTextStyle().bigText("${reminder.title}\n${reminder.customer}\n${reminderChecklistText(reminder.items)}"))
                .setContentIntent(pending).setAutoCancel(true)
                .addAction(0, "مشاهده لیست", pending)
                .addAction(0, "تعویق ۱۰ دقیقه", action("snooze"))
                .addAction(0, "خرید انجام شد", action("done")).build()
            try { manager.notify(id.hashCode(), notification) }
            catch (e: Exception) { dao.releaseClaim(id, expected); throw e }
            val next = nextShoppingDay(System.currentTimeMillis(), reminder.weekdays.split(',').mapNotNull { it.toIntOrNull() }.toSet(), reminder.hour, reminder.minute)
            if (next != null) {
                val updated = reminder.copy(dueAt = next, notifiedAt = expected)
                // Never overwrite an edit, snooze, deletion or completion racing with delivery.
                if (dao.advance(id, expected, next) == 1) scheduleShoppingReminder(context, updated)
            }
    return true
}

class ShoppingReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val id = inputData.getString("id") ?: return@withContext Result.failure()
            if (deliverShoppingReminder(applicationContext, id, inputData.getLong("due", 0))) Result.success() else Result.retry()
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
                    if (old.done || old.notifiedAt != intent.getLongExtra("due", -1)) return@let
                    cancelShoppingReminder(context, id)
                    val updated = if (intent.action == "done") old.copy(done = true)
                        else old.copy(dueAt = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(10), notifiedAt = 0)
                    dao.save(updated)
                    if (!updated.done) scheduleShoppingReminder(context, updated)
                }
            } finally { pending.finish() }
        }
    }
}
