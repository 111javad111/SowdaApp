package com.example.arioonefactor

import android.app.AlarmManager
import android.content.Context
import android.os.Build
import androidx.test.platform.app.InstrumentationRegistry
import com.example.arioonefactor.business.*
import com.example.arioonefactor.utils.BackupDatabaseAccess
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.runBlocking
import androidx.work.WorkManager
import org.junit.Assume.assumeTrue
import org.junit.Assert.assertTrue
import org.junit.Test

/** CI kills the target process after this returns, then checks the system notification in Doze. */
class ClosedAppAlarmTest {
    @Test fun armSystemAlarmForExternalProcessDeathTest() = runBlocking {
        assumeTrue(Build.VERSION.SDK_INT >= 35)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertTrue(canScheduleExactShoppingAlarms(context))
        assertTrue(canShowShoppingNotifications(context))
        val db = EntryPointAccessors.fromApplication(context.applicationContext, BackupDatabaseAccess::class.java).database()
        val reminder = ShoppingReminder(id = "closed-app-alarm-proof", title = "آزمون یادآور با برنامه بسته", customer = "مشتری آزمایشی",
            items = encodeChecklist(listOf(ShoppingLine("ابزار", "2", "عدد", "آزمون واقعی"))), note = "",
            dueAt = System.currentTimeMillis() + 35_000L, hour = 9, minute = 0)
        db.businessWorkDao().save(reminder)
        scheduleShoppingReminder(context, reminder)
        // Deliberately remove fallback, proving delivery is through AlarmManager, not WorkManager.
        WorkManager.getInstance(context).cancelAllWorkByTag("shopping-${reminder.id}").result.get()
        assertTrue((context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms())
    }
}
