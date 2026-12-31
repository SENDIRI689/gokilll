package com.rzz.launcher

import android.app.ActivityManager
import android.content.Context

/** Launcher-internal profiles only. They never touch CPU/GPU or system settings. */
object PerfProfile {
    data class Eff(val animMs: Long, val cacheIcons: Boolean)

    fun resolve(c: Context, p: Prefs): Eff {
        var m = p.str("perf", "adaptive")
        if (m == "adaptive") {
            val am = c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            m = if (am.isLowRamDevice || am.memoryClass < 192) "lowram" else "visual"
        }
        return when (m) {
            "performance" -> Eff(0, true)
            "visual" -> Eff(240, true)
            "lowram", "battery" -> Eff(0, false)
            else -> Eff(0, true)
        }
    }
}
