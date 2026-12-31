package com.rzz.launcher

import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

object ShizukuState {
    fun isBinderConnected(): Boolean = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
    fun isSupported(): Boolean = !isBinderConnected() || runCatching { !Shizuku.isPreV11() }.getOrDefault(false)

    fun hasPermission(): Boolean =
        isBinderConnected() && runCatching { Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED }
            .getOrDefault(false)

    fun uid(): Int? = if (isBinderConnected()) runCatching { Shizuku.getUid() }.getOrNull() else null

    fun mode(): String? {
        val serviceUid = uid() ?: return null
        return when (serviceUid) {
            0 -> "Root (UID 0)"
            2000 -> "ADB / shell (UID 2000)"
            else -> "UID khusus: $serviceUid"
        }
    }
}
