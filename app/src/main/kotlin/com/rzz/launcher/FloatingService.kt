package com.rzz.launcher

import android.app.Service
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.*

/**
 * Floating panels drawn by the launcher itself with the "display over other apps" permission.
 * They are launcher panels (app list, notes), NOT system freeform windows: Android does not let a normal app resize or move other apps' windows.
 */
class FloatingService : Service() {
    private lateinit var wm: WindowManager
    private val panels = mutableListOf<View>()
    private val sizes = listOf(260 to 320, 320 to 440, 180 to 220)

    override fun onBind(i: Intent?): IBinder? = null
    override fun onCreate() { super.onCreate(); wm = getSystemService(WINDOW_SERVICE) as WindowManager }

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        when (i?.action) {
            "add" -> if (Settings.canDrawOverlays(this)) add(i.getStringExtra("kind") ?: "apps")
                     else Toast.makeText(this, L.t("Izin overlay belum diberikan"), Toast.LENGTH_LONG).show()
            "closeAll" -> closeAll()
        }
        if (panels.isEmpty()) stopSelf()
        return START_NOT_STICKY
    }

    override fun onConfigurationChanged(c: Configuration) {
        super.onConfigurationChanged(c)
        val dm = resources.displayMetrics
        for (v in panels) {
            val lp = v.tag as WindowManager.LayoutParams
            lp.x = lp.x.coerceIn(0, (dm.widthPixels - lp.width).coerceAtLeast(0))
            lp.y = lp.y.coerceIn(0, (dm.heightPixels - dp(60)).coerceAtLeast(0))
            runCatching { wm.updateViewLayout(v, lp) }
        }
    }

    override fun onDestroy() { closeAll(); super.onDestroy() }

    private fun closeAll() { panels.toList().forEach { runCatching { wm.removeView(it) } }; panels.clear() }

    private fun add(kind: String) {
        val prefs = Prefs(this)
        L.sync(prefs)
        val notes = kind == "notes"
        var sizeIdx = 0
        var minimized = false
        val lp = WindowManager.LayoutParams(
            dp(sizes[0].first), dp(sizes[0].second), WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            (if (notes) 0 else WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = dp(20 + 30 * panels.size); y = dp(80 + 30 * panels.size) }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply { cornerRadius = dp(16).toFloat(); setColor(Color.parseColor("#1B1229")); setStroke(2, Color.parseColor("#9B5CFF")) }
        }
        val content: View = if (notes) EditText(this).apply {
            setText(prefs.str("float_note", "")); setTextColor(Color.WHITE); setHintTextColor(Color.GRAY); hint = L.t("Catatan"); gravity = Gravity.TOP
            addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(e: Editable?) { prefs.setStr("float_note", e?.toString() ?: "") }
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            })
        } else {
            val pm = packageManager
            val apps = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                .filter { it.activityInfo.packageName != packageName }
                .map { it.loadLabel(pm).toString() to it.activityInfo.packageName }.sortedBy { it.first.lowercase() }
            ListView(this).apply {
                adapter = object : ArrayAdapter<String>(this@FloatingService, android.R.layout.simple_list_item_1, apps.map { it.first }) {
                    override fun getView(p: Int, cv: View?, parent: android.view.ViewGroup): View =
                        super.getView(p, cv, parent).also { (it as TextView).setTextColor(Color.WHITE) }
                }
                setOnItemClickListener { _, _, p, _ ->
                    pm.getLaunchIntentForPackage(apps[p].second)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)?.let { startActivity(it) }
                }
            }
        }

        val bar = LinearLayout(this).apply { setBackgroundColor(Color.parseColor("#241735")); gravity = Gravity.CENTER_VERTICAL; setPadding(dp(8), 0, dp(4), 0) }
        val title = TextView(this).apply { text = L.t(if (notes) "Catatan" else "Aplikasi"); setTextColor(Color.WHITE); setPadding(0, dp(8), 0, dp(8)) }
        fun btn(t: String, click: () -> Unit) = TextView(this).apply { text = t; textSize = 18f; setTextColor(Color.parseColor("#D4B5FF")); setPadding(dp(10), dp(4), dp(10), dp(4)); setOnClickListener { click() } }
        bar.addView(title, LinearLayout.LayoutParams(0, -2, 1f))
        bar.addView(btn("\u2013") {
            minimized = !minimized
            content.visibility = if (minimized) View.GONE else View.VISIBLE
            lp.height = if (minimized) WindowManager.LayoutParams.WRAP_CONTENT else dp(sizes[sizeIdx].second)
            wm.updateViewLayout(root, lp)
        })
        bar.addView(btn("\u25A2") {
            sizeIdx = (sizeIdx + 1) % sizes.size; minimized = false; content.visibility = View.VISIBLE
            lp.width = dp(sizes[sizeIdx].first); lp.height = dp(sizes[sizeIdx].second); wm.updateViewLayout(root, lp)
        })
        bar.addView(btn("\u2715") {
            runCatching { wm.removeView(root) }; panels.remove(root); if (panels.isEmpty()) stopSelf()
        })
        var dx = 0f; var dy = 0f; var sx = 0; var sy = 0
        title.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { dx = e.rawX; dy = e.rawY; sx = lp.x; sy = lp.y }
                MotionEvent.ACTION_MOVE -> { lp.x = sx + (e.rawX - dx).toInt(); lp.y = sy + (e.rawY - dy).toInt(); wm.updateViewLayout(root, lp) }
            }
            true
        }
        root.addView(bar, LinearLayout.LayoutParams(-1, -2))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        root.tag = lp
        wm.addView(root, lp)
        panels.add(root)
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
