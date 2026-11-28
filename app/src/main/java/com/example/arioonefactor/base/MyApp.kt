package com.example.arioonefactor.base

import android.app.Application
import android.os.Build
import com.example.arioonefactor.data.local.store.FontPreferences
import com.example.arioonefactor.notification.createChannel
import com.example.arioonefactor.notification.scheduleDailyMotivation
import com.example.arioonefactor.notification.cancelDailyMotivation
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@HiltAndroidApp
class MyApp : Application() {
    @Inject lateinit var fontPreferences: FontPreferences
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        val process = if (Build.VERSION.SDK_INT >= 28) Application.getProcessName() else {
            java.io.File("/proc/self/cmdline").inputStream().use { input ->
                input.readBytes().toString(Charsets.UTF_8).trimEnd('\u0000')
            }
        }
        if (process.endsWith(":restart")) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) createChannel(this)
        applicationScope.launch {
            // Reschedule imported reminders only after the database has applied any pending restore.
            runCatching {
                val db = com.example.arioonefactor.business.businessDb(this@MyApp)
                db.businessWorkDao().reminders().first().filter { !it.done }.forEach {
                    com.example.arioonefactor.business.scheduleShoppingReminder(this@MyApp, it)
                }
            }
        }
        applicationScope.launch {
            if (fontPreferences.notificationFlow.first()) scheduleDailyMotivation(this@MyApp)
            else cancelDailyMotivation(this@MyApp)
        }
    }
}
