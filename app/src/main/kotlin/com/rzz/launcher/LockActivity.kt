package com.rzz.launcher

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.widget.*

/**
 * RZZ launcher lockscreen. It is an app-level screen shown by the launcher after the screen turns off.
 * It does NOT replace Android Keyguard: notifications, other launchers or recents can still reach other apps.
 */
class LockActivity : Activity() {
    private lateinit var prefs: Prefs
    private val entered = StringBuilder()
    private lateinit var dots: TextView
    private lateinit var msg: TextView

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        prefs = Prefs(this); L.sync(prefs)
        val st = prefs.style("lockscreen")
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(dp(24), dp(80), dp(24), dp(24)) }
        val tf = Fonts.load(this)
        val clock = TextClock(this).apply {
            val f = if (prefs.bool("clock24", true)) "HH:mm" else "hh:mm"
            format24Hour = f; format12Hour = f
            textSize = prefs.int("clock_size", 72).toFloat(); setTextColor(st.textColor); tf?.let { typeface = it }
        }
        val date = TextClock(this).apply {
            format24Hour = "EEEE, d MMMM"; format12Hour = "EEEE, d MMMM"; textSize = 16f; setTextColor(st.textColor); tf?.let { typeface = it }
        }
        dots = TextView(this).apply { textSize = 28f; setTextColor(st.accentColor); gravity = Gravity.CENTER; setPadding(0, dp(24), 0, dp(8)) }
        msg = TextView(this).apply { textSize = 13f; setTextColor(st.textColor); gravity = Gravity.CENTER; text = L.t(prefs, "Enter PIN") }
        col.addView(clock); col.addView(date); col.addView(dots); col.addView(msg)

        val size = dp(prefs.int("kp_size", 72))
        val grid = GridLayout(this).apply { columnCount = 3 }
        val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "\u260E", "0", "\u232B")
        for (k in keys) grid.addView(Button(this).apply {
            text = k; textSize = 22f; setTextColor(st.textColor); isAllCaps = false; tf?.let { typeface = it }
            background = GradientDrawable().apply {
                cornerRadius = when (prefs.str("kp_shape", "circle")) { "circle" -> size / 2f; "rounded" -> size / 4f; else -> dp(4).toFloat() }
                setColor(st.accentColor and 0x00FFFFFF or 0x44000000)
            }
            setOnClickListener {
                when (k) {
                    "\u232B" -> { if (entered.isNotEmpty()) entered.deleteCharAt(entered.length - 1); render() }
                    "\u260E" -> startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:")))
                    else -> digit(k)
                }
            }
        }, GridLayout.LayoutParams().apply { width = size; height = size; setMargins(dp(8), dp(8), dp(8), dp(8)) })
        col.addView(grid)
        setContentView(ScrollView(this).apply { setBackgroundColor(Color.parseColor("#99000000")); addView(col) })
        render()
    }

    private fun render() { dots.text = (0 until 4).joinToString(" ") { if (it < entered.length) "\u25CF" else "\u25CB" } }

    private fun digit(d: String) {
        val now = System.currentTimeMillis()
        if (now < LockState.blockedUntil) { msg.text = "${L.t(prefs, "Try again in")} ${(LockState.blockedUntil - now) / 1000 + 1}s"; return }
        if (entered.length >= 4) return
        entered.append(d); render()
        if (entered.length == 4) {
            if (prefs.checkPin(entered.toString())) { LockState.locked = false; LockState.fails = 0; finish() }
            else {
                LockState.fails++
                if (LockState.fails >= 3) LockState.blockedUntil = now + minOf(30_000L * (LockState.fails - 2), 300_000L)
                msg.text = L.t(prefs, "Wrong PIN")
                runCatching { (getSystemService(Vibrator::class.java)).vibrate(VibrationEffect.createOneShot(200, VibrationEffect.DEFAULT_AMPLITUDE)) }
                dots.animate().translationX(24f).setDuration(60).withEndAction { dots.animate().translationX(0f).setDuration(60).start() }.start()
                entered.setLength(0); render()
            }
        }
    }

    @Deprecated("Back is disabled on lockscreen") override fun onBackPressed() {}
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
