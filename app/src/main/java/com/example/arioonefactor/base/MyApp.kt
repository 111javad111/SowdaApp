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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) createChannel(this)
        applicationScope.launch {
            if (fontPreferences.notificationFlow.first()) scheduleDailyMotivation(this@MyApp)
            else cancelDailyMotivation(this@MyApp)
        }
    }
}
