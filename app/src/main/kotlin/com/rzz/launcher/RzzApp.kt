package com.rzz.launcher

import android.app.Application
import android.os.SystemClock

class RzzApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startElapsed = SystemClock.elapsedRealtime()
        val old = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            runCatching { openFileOutput("crash.log", MODE_APPEND).use { it.write("${System.currentTimeMillis()} ${e.stackTraceToString()}\n".toByteArray()) } }
            old?.uncaughtException(t, e)
        }
    }
    companion object { var startElapsed = 0L }
}
