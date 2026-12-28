package com.example.arioonefactor.base

import android.app.Application
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.room.Room
import com.example.arioonefactor.data.local.db.DataBase
import com.example.arioonefactor.notification.createChannel
import com.example.arioonefactor.notification.createReminderChannel
import com.example.arioonefactor.notification.scheduleDailyMotivation
import com.example.arioonefactor.notification.schedulePurchaseReminders
import dagger.hilt.android.HiltAndroidApp





@HiltAndroidApp
class MyApp : Application() {


    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate() {
        super.onCreate()



        createChannel(this)
        scheduleDailyMotivation(this)
    }
}