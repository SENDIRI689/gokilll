package com.rzz.launcher

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.provider.Settings
import android.widget.*

object CenterUi {
    private var torchOn = false

    fun notificationEnabled(c: Context): Boolean {
        val enabled = Settings.Secure.getString(c.contentResolver, "enabled_notification_listeners")
            ?.split(':')
            ?.mapNotNull { android.content.ComponentName.unflattenFromString(it) }
            .orEmpty()
        return android.content.ComponentName(c, RzzNotificationService::class.java) in enabled
    }

    fun showNotifications(act: Activity) {
        if (!notificationEnabled(act)) {
            AlertDialog.Builder(act).setTitle(L.t("Notification Center"))
                .setMessage(L.t("Izin akses notifikasi diperlukan. Anda bisa mencabutnya kapan saja di pengaturan yang sama."))
                .setPositiveButton(L.t("Buka pengaturan")) { _, _ -> act.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                .setNegativeButton(L.t("Batal"), null).show(); return
        }
        val list = RzzNotificationService.active()
        val pm = act.packageManager
        val groups = list.groupBy { it.packageName }
        val labels = mutableListOf<String>(); val items = mutableListOf<android.service.notification.StatusBarNotification>()
        for ((pkg, ns) in groups) {
            val app = runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
            for (n in ns) {
                val e = n.notification.extras
                labels.add("$app (${ns.size})\n${e.getCharSequence("android.title") ?: ""}: ${e.getCharSequence("android.text") ?: ""}")
                items.add(n)
            }
        }
        AlertDialog.Builder(act).setTitle("Notifikasi (${items.size})")
            .setItems(if (labels.isEmpty()) arrayOf(L.t("Tidak ada notifikasi")) else labels.toTypedArray()) { _, i ->
                if (items.isNotEmpty()) runCatching { items[i].notification.contentIntent?.send() }
            }
            .setNeutralButton(L.t("Hapus semua")) { _, _ -> RzzNotificationService.instance?.cancelAllNotifications() }
            .setNegativeButton(L.t("Tutup"), null).show()
    }

    fun showControl(act: Activity) {
        val col = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL; setPadding(40, 30, 40, 10) }
        val bm = act.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val cm = act.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
        val net = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Seluler"
            else -> "Terhubung"
        }
        col.addView(TextView(act).apply { text = "Baterai: ${bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)}%   Jaringan: $net" })
        val am = act.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        col.addView(TextView(act).apply { text = L.t("Volume media") })
        col.addView(SeekBar(act).apply {
            max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC); progress = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(b: SeekBar, p: Int, u: Boolean) { if (u) am.setStreamVolume(AudioManager.STREAM_MUSIC, p, 0) }
                override fun onStartTrackingTouch(b: SeekBar) {}
                override fun onStopTrackingTouch(b: SeekBar) {}
            })
        })
        col.addView(TextView(act).apply { text = L.t("Kecerahan (jendela launcher)") })
        col.addView(SeekBar(act).apply {
            max = 100; progress = 60
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(b: SeekBar, p: Int, u: Boolean) {
                    act.window.attributes = act.window.attributes.apply { screenBrightness = (p.coerceAtLeast(5)) / 100f }
                }
                override fun onStartTrackingTouch(b: SeekBar) {}
                override fun onStopTrackingTouch(b: SeekBar) {}
            })
        })
        fun tile(label: String, action: () -> Unit) = col.addView(Button(act).apply { text = label; isAllCaps = false; setOnClickListener { runCatching(action).onFailure { Toast.makeText(act, L.t("Tidak tersedia"), Toast.LENGTH_SHORT).show() } } })
        tile(L.t("Wi-Fi")) { act.startActivity(Intent(Settings.Panel.ACTION_WIFI)) }
        tile(L.t("Internet")) { act.startActivity(Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)) }
        tile(L.t("Bluetooth")) { act.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
        tile(L.t("Mode pesawat")) { act.startActivity(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)) }
        tile(L.t("Rotasi & Mode gelap (Display)")) { act.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS)) }
        tile(L.t("Panel volume")) { act.startActivity(Intent(Settings.Panel.ACTION_VOLUME)) }
        tile(L.t("Senter (toggle)")) {
            val c = act.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val id = c.cameraIdList.first { c.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
            torchOn = !torchOn; c.setTorchMode(id, torchOn)
        }
        AlertDialog.Builder(act).setTitle(L.t("RZZ Control Center")).setView(ScrollView(act).apply { addView(col) }).setNegativeButton(L.t("Tutup"), null).show()
    }
}
