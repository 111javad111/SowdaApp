package com.example.arioonefactor.base

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process

/** A visible trampoline in a separate process: no alarm permission or background-launch race. */
class RestartActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val oldPid = intent.getIntExtra("old_pid", -1)
        if (oldPid > 0 && oldPid != Process.myPid()) Process.killProcess(oldPid)
        Handler(Looper.getMainLooper()).postDelayed({
            val launch = packageManager.getLaunchIntentForPackage(packageName)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                startActivity(launch)
            }
            finishAndRemoveTask()
            Process.killProcess(Process.myPid())
        }, 350)
    }
}

fun restartAfterRestore(context: Context) {
    context.startActivity(Intent(context, RestartActivity::class.java)
        .putExtra("old_pid", Process.myPid())
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK))
}
