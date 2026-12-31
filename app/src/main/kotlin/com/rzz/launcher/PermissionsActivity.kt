package com.rzz.launcher

import android.app.Activity
import android.app.AppOpsManager
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class PermissionsActivity : Activity() {
    private lateinit var content: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(40), dp(16), dp(24))
        }
        setContentView(ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0B0712"))
            addView(content)
        })
    }

    override fun onResume() {
        super.onResume()
        if (::content.isInitialized) render()
    }

    private fun render() {
        content.removeAllViews()
        addText("RZZ Permissions", 24f, "#F5F0FC")
        addText("Izin opsional hanya diminta saat fitur terkait digunakan. Periksa kembali status setelah kembali dari Pengaturan.", 14f, "#B7A9C9")

        permission(
            "Default Home App",
            "Menjadikan RZZ sebagai aplikasi Home. Android meminta konfirmasi melalui pengaturan aplikasi default.",
            if (isHomeRoleHeld()) "Granted" else "Not Granted",
            "Buka Home settings"
        ) { openSettings(Intent(Settings.ACTION_HOME_SETTINGS)) }
        permission(
            "App discovery",
            "Mendeteksi aktivitas peluncur melalui kueri ACTION_MAIN + CATEGORY_LAUNCHER yang dibatasi.",
            "Not Required",
            "Kueri terbatas"
        ) { explain("Tidak ada izin runtime yang diperlukan untuk daftar peluncur.") }
        permission(
            "Usage Access",
            "Dipakai hanya untuk daftar Recent Apps berbasis UsageStatsManager. Tanpa akses ini, fitur menampilkan petunjuk.",
            if (hasUsageAccess()) "Granted" else "Not Granted",
            "Buka Usage Access"
        ) { openSettings(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
        permission(
            "Notification Access",
            "Dibutuhkan untuk membaca notifikasi hanya setelah pengguna mengaktifkan RZZ Notification Listener.",
            if (CenterUi.notificationEnabled(this)) "Granted" else "Not Granted",
            "Buka Notification Access"
        ) { openSettings(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        permission(
            "Display over other apps",
            "Hanya untuk panel aplikasi/catatan RZZ yang digambar di atas aplikasi lain.",
            if (Settings.canDrawOverlays(this)) "Granted" else "Not Granted",
            "Buka Overlay settings"
        ) {
            openSettings(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
        permission(
            "Wallpaper",
            "SET_WALLPAPER diperlukan untuk menerapkan pilihan pengguna ke Home Screen atau Lock Screen. Gambar dipilih lewat SAF.",
            if (checkSelfPermission(android.Manifest.permission.SET_WALLPAPER) == android.content.pm.PackageManager.PERMISSION_GRANTED) "Granted" else "Not Granted",
            "Pilih wallpaper"
        ) { startActivity(Intent(this, SettingsActivity::class.java)) }
        permission(
            "Widgets",
            "Widget memakai AppWidgetHost dan persetujuan binding resmi Android; tidak memerlukan izin widget tambahan.",
            "Not Required",
            "Buka Home Screen"
        ) { startActivity(Intent(this, HomeActivity::class.java)) }
        permission(
            "Haptic feedback",
            "VIBRATE dipakai oleh keypad RZZ Lockscreen; umpan balik sentuh pada ikon menggunakan mekanisme View Android.",
            if (checkSelfPermission(android.Manifest.permission.VIBRATE) == android.content.pm.PackageManager.PERMISSION_GRANTED) "Granted" else "Not Granted",
            "Dikelola Android"
        ) { explain("VIBRATE adalah izin normal dan tidak memiliki halaman izin runtime.") }
        permission(
            "Post notifications",
            "RZZ tidak membuat notifikasi sendiri, jadi POST_NOTIFICATIONS tidak diminta. Ini berbeda dari Notification Access.",
            "Not Required",
            "Tidak digunakan"
        ) { explain("RZZ tidak meminta izin mengirim notifikasi.") }
        permission(
            "Shizuku",
            "Integrasi opsional. Binder Shizuku harus aktif dan pengguna harus memberi izin secara terpisah.",
            when {
                !ShizukuState.isBinderConnected() -> "Shizuku Disconnected"
                !ShizukuState.isSupported() -> "Unsupported"
                ShizukuState.hasPermission() -> "Granted"
                else -> "Not Granted"
            },
            "Buka Shizuku"
        ) { startActivity(Intent(this, ShizukuIntegrationActivity::class.java)) }
    }

    private fun isHomeRoleHeld(): Boolean = runCatching {
        val roleManager = getSystemService(RoleManager::class.java)
        roleManager?.isRoleHeld(RoleManager.ROLE_HOME) == true
    }.getOrDefault(false)

    private fun hasUsageAccess(): Boolean = runCatching {
        val ops = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), packageName) ==
            AppOpsManager.MODE_ALLOWED
    }.getOrDefault(false)

    private fun permission(name: String, description: String, status: String, action: String, onClick: () -> Unit) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.parseColor("#1B1229"))
                setStroke(1, Color.parseColor("#38264C"))
            }
        }
        card.addView(TextView(this).apply {
            text = name
            textSize = 17f
            setTextColor(Color.parseColor("#BB86FC"))
        })
        card.addView(TextView(this).apply {
            text = description
            textSize = 13f
            setTextColor(Color.parseColor("#B7A9C9"))
            setPadding(0, dp(6), 0, dp(6))
        })
        card.addView(TextView(this).apply {
            text = "Status: $status"
            textSize = 14f
            setTextColor(if (status == "Granted" || status == "Not Required") Color.parseColor("#9BE7B0") else Color.parseColor("#FFD180"))
        })
        card.addView(Button(this).apply {
            text = action
            isAllCaps = false
            setOnClickListener { onClick() }
        })
        content.addView(card, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
    }

    private fun addText(text: String, size: Float, color: String) {
        content.addView(TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(Color.parseColor(color))
            setPadding(0, dp(4), 0, dp(8))
        })
    }

    private fun openSettings(intent: Intent) {
        runCatching { startActivity(intent) }
            .onFailure { Toast.makeText(this, "Pengaturan ini tidak tersedia pada perangkat.", Toast.LENGTH_LONG).show() }
    }

    private fun explain(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
