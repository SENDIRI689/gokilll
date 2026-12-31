package com.rzz.launcher

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import rikka.shizuku.Shizuku

class ShizukuIntegrationActivity : Activity() {
    private lateinit var content: LinearLayout
    private val requestCode = 701
    private val permissionResult = Shizuku.OnRequestPermissionResultListener { code, _ ->
        if (code == requestCode) render()
    }
    private val binderReceived = Shizuku.OnBinderReceivedListener { render() }
    private val binderDead = Shizuku.OnBinderDeadListener { render() }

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
        Shizuku.addRequestPermissionResultListener(permissionResult)
        Shizuku.addBinderReceivedListener(binderReceived)
        Shizuku.addBinderDeadListener(binderDead)
        render()
    }

    override fun onResume() {
        super.onResume()
        if (::content.isInitialized) render()
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionResult)
        Shizuku.removeBinderReceivedListener(binderReceived)
        Shizuku.removeBinderDeadListener(binderDead)
        super.onDestroy()
    }

    private fun render() {
        content.removeAllViews()
        text("Shizuku Integration", 24f, "#F5F0FC")
        text(
            "Fitur opsional. RZZ tidak memerlukan Shizuku untuk fungsi launcher biasa dan tidak menggunakannya untuk membaca data aplikasi lain atau melewati keamanan Android.",
            14f,
            "#B7A9C9"
        )

        val connected = ShizukuState.isBinderConnected()
        val granted = ShizukuState.hasPermission()
        val uid = ShizukuState.uid()
        val state = when {
            !connected -> "Shizuku Disconnected"
            !ShizukuState.isSupported() -> "Unsupported"
            granted -> "Granted"
            else -> "Not Granted"
        }
        status("Shizuku service", if (connected) "Terhubung" else "Belum berjalan / tidak terpasang")
        status("Binder", if (connected) "Aktif" else "Terputus")
        status("Izin RZZ Launcher", state)
        status("UID Shizuku", uid?.toString() ?: "Tidak tersedia")
        status("Mode", ShizukuState.mode() ?: "Tidak tersedia")
        status(
            "Shizuku app",
            if (packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api") != null) "Terpasang" else "Belum terpasang"
        )

        button("Connect / buka Shizuku", content) {
            if (ShizukuState.isBinderConnected()) {
                render()
            } else {
                val launch = packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
                if (launch != null) startActivity(launch)
                else startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/download/")))
            }
        }
        button("Request Permission", content) {
            if (!ShizukuState.isBinderConnected()) {
                Toast.makeText(this, "Jalankan Shizuku terlebih dahulu.", Toast.LENGTH_LONG).show()
            } else if (ShizukuState.hasPermission()) {
                Toast.makeText(this, "Izin Shizuku RZZ sudah diberikan.", Toast.LENGTH_SHORT).show()
            } else {
                runCatching { Shizuku.requestPermission(requestCode) }
                    .onFailure { Toast.makeText(this, "Gagal meminta izin: ${it.message}", Toast.LENGTH_LONG).show() }
            }
        }
        button("Check Status", content) { render() }
        text(
            "Mode ADB biasanya menggunakan UID 2000 dan memiliki izin terbatas; mode Root menggunakan UID 0 hanya jika Shizuku/Sui memang dijalankan sebagai root. RZZ tidak menjalankan operasi istimewa saat ini.",
            13f,
            "#B7A9C9"
        )
    }

    private fun status(label: String, value: String) {
        text("$label: $value", 15f, if (value == "Granted" || value == "Terhubung" || value == "Aktif") "#9BE7B0" else "#FFD180")
    }

    private fun text(value: String, size: Float, color: String) {
        content.addView(TextView(this).apply {
            text = value
            textSize = size
            setTextColor(Color.parseColor(color))
            setPadding(0, dp(5), 0, dp(5))
        })
    }

    private fun button(label: String, parent: LinearLayout, action: () -> Unit) {
        parent.addView(Button(this).apply {
            text = label
            isAllCaps = false
            background = GradientDrawable().apply {
                cornerRadius = dp(14).toFloat()
                setColor(Color.parseColor("#9B5CFF"))
            }
            setOnClickListener { action() }
        })
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
