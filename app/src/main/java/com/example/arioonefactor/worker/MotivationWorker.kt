package com.example.arioonefactor.worker

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.example.arioonefactor.MainActivity
import com.example.arioonefactor.R
import java.util.Calendar

class MotivationWorker(
    context: Context,
    params: WorkerParameters
) : Worker(context, params) {

    override fun doWork(): Result {

        Log.d("MotivationWorker", "Worker started")

        val message = getWeeklyMessage()

        val intent = Intent(applicationContext, MainActivity::class.java)

        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(
            applicationContext,
            "motivation_channel"
        )
            .setSmallIcon(R.drawable.sevda_combo)
            .setContentTitle("سودا")
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val manager =
            applicationContext.getSystemService(NotificationManager::class.java)

        manager.notify(1001, notification)

        return Result.success()
    }

    private fun getWeeklyMessage(): String {
        return when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {

            Calendar.SATURDAY ->
                "در طلب روزی سست نباش؛ تلاش کن تا سربار دیگران نشوی."

            Calendar.SUNDAY ->
                "از تجارت و کسب دست نکش؛ کار کن تا خدا به کارت برکت دهد."

            Calendar.MONDAY ->
                "در طلب روزی حلال تلاش کن؛ که آن همانند جهاد در راه خداست."

            Calendar.TUESDAY ->
                "کسی که برای روزی حلال تلاش می‌کند، مانند مجاهد در راه خداست."

            Calendar.WEDNESDAY ->
                "کسی که از تلاش برای روزی حلال خسته شود، آمرزیده خواهد شد."

            Calendar.THURSDAY ->
                "پاکیزه‌ترین روزی، آن است که انسان از دسترنج خود به دست آورد."

            Calendar.FRIDAY ->
                "نورانیت دل از لقمه حلال است."

            else ->
                "در طلب روزی حلال بکوش؛ که یاور دین و زندگی توست."
        }
    }

}
