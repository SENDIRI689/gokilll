package com.rzz.launcher

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class RzzNotificationService : NotificationListenerService() {
    override fun onListenerConnected() { instance = this }
    override fun onListenerDisconnected() { if (instance === this) instance = null }
    companion object {
        @Volatile var instance: RzzNotificationService? = null
        fun active(): List<StatusBarNotification> {
            val service = instance ?: return emptyList()
            if (!CenterUi.notificationEnabled(service)) return emptyList()
            return runCatching { service.activeNotifications.toList() }.getOrNull() ?: emptyList()
        }
    }
}
