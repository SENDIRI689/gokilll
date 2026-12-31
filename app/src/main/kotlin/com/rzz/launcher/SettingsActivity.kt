package com.rzz.launcher

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.View
import android.widget.*

class SettingsActivity : Activity() {
    private lateinit var prefs: Prefs
    private lateinit var col: LinearLayout
    private val purple = Color.parseColor("#9B5CFF")

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        prefs = Prefs(this); L.sync(prefs)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(48), dp(16), dp(24)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Color.parseColor("#0B0712")); addView(col) })
        build()
    }

    private fun build() {
        col.removeAllViews()
        text(L.t(prefs, "RZZ Settings"), 24f, "#F5F0FC")
        card(L.t(prefs, "Default Launcher")) {
            text(L.t("Pilih RZZ Launcher sebagai aplikasi layar utama default."), 13f, "#B7A9C9", it)
            button(L.t("Buka pengaturan Aplikasi default"), it) { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
        }
        card(L.t(prefs, "RZZ Permissions")) {
            text("Periksa status izin launcher dan buka halaman pengaturan Android yang sesuai.", 13f, "#B7A9C9", it)
            button("Buka Permission Manager", it) { startActivity(Intent(this, PermissionsActivity::class.java)) }
        }
        card(L.t(prefs, "Advanced")) {
            text("Integrasi Shizuku opsional; launcher tetap berfungsi normal tanpa Shizuku.", 13f, "#B7A9C9", it)
            button("Shizuku Integration", it) { startActivity(Intent(this, ShizukuIntegrationActivity::class.java)) }
        }
        card(L.t(prefs, "Home Screen")) {
            text("${L.t("Kolom grid")}: ${prefs.columns}", 14f, "#F5F0FC", it)
            it.addView(SeekBar(this).apply {
                max = 2; progress = prefs.columns - 4; tint()
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(b: SeekBar, p: Int, u: Boolean) { if (u) prefs.columns = p + 4 }
                    override fun onStartTrackingTouch(b: SeekBar) {}
                    override fun onStopTrackingTouch(b: SeekBar) { build() }
                })
            })
            text("${L.t("Ukuran ikon")}: ${prefs.iconSizeDp}dp", 14f, "#F5F0FC", it)
            it.addView(SeekBar(this).apply {
                max = 40; progress = prefs.iconSizeDp - 40; tint()
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(b: SeekBar, p: Int, u: Boolean) { if (u) prefs.iconSizeDp = p + 40 }
                    override fun onStartTrackingTouch(b: SeekBar) {}
                    override fun onStopTrackingTouch(b: SeekBar) { build() }
                })
            })
            it.addView(Switch(this).apply {
                text = L.t("Tampilkan label"); setTextColor(Color.parseColor("#F5F0FC")); isChecked = prefs.showLabels
                thumbTintList = ColorStateList.valueOf(Color.parseColor("#D4B5FF"))
                trackTintList = ColorStateList.valueOf(purple)
                setOnCheckedChangeListener { _, c -> prefs.showLabels = c }
            })
        }
        card(L.t(prefs, "UI Style (Hybrid)")) {
            for (c in OsStyle.components) button("${c}: ${prefs.style(c).label}", it) {
                val st = OsStyle.values()
                AlertDialog.Builder(this).setTitle(c).setItems(st.map { s -> s.label }.toTypedArray()) { _, w -> prefs.setStyle(c, st[w]); build() }.show()
            }
        }
        card(L.t(prefs, "Backup & Restore")) {
            button(L.t("Export konfigurasi (JSON, tanpa PIN)"), it) {
                startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json").putExtra(Intent.EXTRA_TITLE, "rzz-config.json"), 1)
            }
            button(L.t("Import konfigurasi"), it) {
                startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 2)
            }
            button(L.t("Backup ZIP"), it) { startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/zip").putExtra(Intent.EXTRA_TITLE, "rzz-backup.zip"), 3) }
            button(L.t("Restore dari ZIP"), it) { startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/zip"), 4) }
            button(L.t("Reset (PIN dipertahankan)"), it) { prefs.reset(); build() }
            button(L.t("Tampilkan semua aplikasi tersembunyi"), it) { prefs.hidden = emptySet(); build() }
        }
        card(L.t(prefs, "Icons & Fonts")) {
            button("${L.t("Bentuk ikon")}: ${prefs.str("icon_shape", "style")}", it) {
                val o = listOf("style", "circle", "square")
                AlertDialog.Builder(this).setItems(o.toTypedArray()) { _, w -> prefs.setStr("icon_shape", o[w]); build() }.show()
            }
            text(L.t("Ganti ikon per aplikasi: tahan lama aplikasi di App Drawer."), 12f, "#B7A9C9", it)
            button(L.t("Impor font (TTF/OTF)"), it) { startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 8) }
            button(L.t("Reset font"), it) { Fonts.reset(this); Toast.makeText(this, L.t("Font direset"), Toast.LENGTH_SHORT).show() }
            button(L.t("Ulangi Setup Wizard"), it) { prefs.setBool("setup_done", false); Toast.makeText(this, L.t("Wizard muncul saat kembali ke Home"), Toast.LENGTH_SHORT).show() }
        }
        card(L.t(prefs, "Icon pack")) {
            val packs = IconPacks.list(this)
            text(if (packs.isEmpty()) "Tidak ada icon pack ADW/Nova yang terpasang." else "Icon pack terdeteksi: ${packs.size}", 12f, "#B7A9C9", it)
            button("${L.t("Icon pack")}: ${prefs.str("icon_pack", "").ifEmpty { "Default" }}", it) {
                AlertDialog.Builder(this).setItems((listOf("Default") + packs.map { p -> p.label }).toTypedArray()) { _, w ->
                    prefs.setStr("icon_pack", if (w == 0) "" else packs[w - 1].pkg); build()
                }.show()
            }
        }
        card(L.t(prefs, "Floating Windows")) {
            text(L.t("Panel melayang milik launcher (bukan jendela sistem). Butuh izin Tampil di atas aplikasi lain."), 12f, "#B7A9C9", it)
            button(L.t("Beri izin overlay"), it) { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:$packageName"))) }
            button(L.t("Buka panel aplikasi"), it) { startService(Intent(this, FloatingService::class.java).setAction("add").putExtra("kind", "apps")) }
            button(L.t("Buka panel catatan"), it) { startService(Intent(this, FloatingService::class.java).setAction("add").putExtra("kind", "notes")) }
            button(L.t("Tutup semua panel"), it) { startService(Intent(this, FloatingService::class.java).setAction("closeAll")) }
        }
        card(L.t(prefs, "Wallpaper")) {
            slider(it, "Blur wallpaper", "wp_blur", 0, 100, 0)
            slider(it, "Redup wallpaper", "wp_dim", 0, 90, 0)
            text(L.t("Efek depth tidak tersedia: Android tidak memberi launcher peta kedalaman. Efek blur dan redup diterapkan ke piksel gambar sebelum dipasang."), 11f, "#B7A9C9", it)
            button(L.t("Pilih untuk Home Screen"), it) { pickImage(5) }
            button(L.t("Pilih untuk Lockscreen (sistem)"), it) { pickImage(6) }
            button(L.t("Pilih untuk keduanya"), it) { pickImage(7) }
            button(L.t("Reset wallpaper"), it) { runCatching { android.app.WallpaperManager.getInstance(this).clear() }; Toast.makeText(this, L.t("Wallpaper direset"), Toast.LENGTH_SHORT).show() }
        }
        card(L.t(prefs, "Gestures")) {
            val acts = listOf("none", "drawer", "notif", "control", "settings", "gaming", "recents", "float")
            for ((k, label, d) in listOf(Triple("g_up", "Geser atas", "drawer"), Triple("g_down", "Geser bawah", "notif"), Triple("g_double", "Ketuk dua kali", "none")))
                button("${L.t(label)}: ${prefs.str(k, d)}", it) {
                    AlertDialog.Builder(this).setTitle(L.t(label)).setItems(acts.toTypedArray()) { _, w -> prefs.setStr(k, acts[w]); build() }.show()
                }
            button(L.t("Reset gesture"), it) { listOf("g_up", "g_down", "g_double").forEach { k -> prefs.setStr(k, if (k == "g_up") "drawer" else if (k == "g_down") "notif" else "none") }; build() }
        }
        card(L.t(prefs, "Sound & Haptic")) {
            for ((k, label, d) in listOf(Triple("haptic", "Haptic feedback saat membuka aplikasi", true), Triple("touch_sound", "Suara sentuh", false)))
                it.addView(Switch(this).apply {
                    text = L.t(label); setTextColor(Color.parseColor("#F5F0FC")); isChecked = prefs.bool(k, d)
                    thumbTintList = ColorStateList.valueOf(Color.parseColor("#D4B5FF")); trackTintList = ColorStateList.valueOf(purple)
                    setOnCheckedChangeListener { _, c -> prefs.setBool(k, c) }
                })
        }
        card(L.t(prefs, "Notification Center")) {
            text(if (CenterUi.notificationEnabled(this)) "Izin akses notifikasi: aktif" else "Izin akses notifikasi: belum diberikan", 13f, "#B7A9C9", it)
            button(L.t("Kelola izin (beri / cabut)"), it) { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        }
        card(L.t(prefs, "Lockscreen")) {
            it.addView(Switch(this).apply {
                text = L.t("Aktifkan RZZ Lockscreen (butuh PIN)"); setTextColor(Color.parseColor("#F5F0FC")); isChecked = prefs.bool("lock_enabled", false)
                thumbTintList = ColorStateList.valueOf(Color.parseColor("#D4B5FF")); trackTintList = ColorStateList.valueOf(purple)
                setOnCheckedChangeListener { v, c ->
                    if (c && !prefs.hasPin) { v.isChecked = false; Toast.makeText(this@SettingsActivity, L.t("Atur PIN terlebih dahulu"), Toast.LENGTH_SHORT).show() }
                    else { prefs.setBool("lock_enabled", c); if (c) LockState.locked = false }
                }
            })
            it.addView(Switch(this).apply {
                text = L.t("Jam 24 jam"); setTextColor(Color.parseColor("#F5F0FC")); isChecked = prefs.bool("clock24", true)
                thumbTintList = ColorStateList.valueOf(Color.parseColor("#D4B5FF")); trackTintList = ColorStateList.valueOf(purple)
                setOnCheckedChangeListener { _, c -> prefs.setBool("clock24", c) }
            })
            slider(it, "Ukuran jam", "clock_size", 40, 120, 72)
            slider(it, "Ukuran tombol keypad", "kp_size", 56, 96, 72)
            button("${L.t("Bentuk keypad")}: ${prefs.str("kp_shape", "circle")}", it) {
                val o = listOf("circle", "rounded", "square")
                AlertDialog.Builder(this).setItems(o.toTypedArray()) { _, w -> prefs.setStr("kp_shape", o[w]); build() }.show()
            }
            button(L.t("Pratinjau lockscreen"), it) { startActivity(Intent(this, LockActivity::class.java)) }
            text(L.t("Batas Android: ini kunci tingkat aplikasi launcher, bukan pengganti Keyguard sistem. Notifikasi, launcher lain, atau recents tetap bisa membuka aplikasi. Anda dapat mengatur Kunci layar Android ke 'Tidak ada' sendiri di Pengaturan, atas risiko Anda; RZZ tidak mengubahnya. Tombol telepon di keypad membuka dialer untuk panggilan darurat. Jika proses RZZ mati, status kunci hilang dan Anda tidak terkunci dari perangkat."), 11f, "#B7A9C9", it)
        }
        card(L.t(prefs, "Performance")) {
            text(L.t("Profil hanya memengaruhi launcher: animasi pindah halaman dan cache ikon. Tidak mengubah CPU/GPU sistem dan tidak otomatis berganti saat Battery Saver aktif."), 12f, "#B7A9C9", it)
            val o = listOf("performance", "visual", "lowram", "adaptive", "battery")
            for (k in o) button((if (prefs.str("perf", "adaptive") == k) "\u2713 " else "") + k, it) { prefs.setStr("perf", k); build() }
        }
        card(L.t(prefs, "Language")) {
            val o = listOf("system", "id", "en")
            for (k in o) button((if (prefs.str("lang", "system") == k) "\u2713 " else "") + k, it) { prefs.setStr("lang", k); L.sync(prefs); build() }
        }
        card(L.t(prefs, "Diagnostics")) { diag(it) }
        card(L.t(prefs, "PIN Security")) {
            text(if (prefs.hasPin) "PIN aktif (disimpan sebagai hash PBKDF2 + salt)" else "PIN belum diatur", 13f, "#B7A9C9", it)
            button(if (prefs.hasPin) "Ubah PIN" else "Atur PIN 4 digit", it) { pinDialog() }
            if (prefs.hasPin) button(L.t("Nonaktifkan PIN"), it) { prefs.clearPin(); build() }
        }
        card(L.t(prefs, "About RZZ")) { text("RZZ Launcher 1.0.0-core\nDeveloper: RZZ\ncom.rzz.launcher", 13f, "#B7A9C9", it) }
    }

    @Deprecated("SAF result") override fun onActivityResult(rq: Int, rs: Int, d: Intent?) {
        super.onActivityResult(rq, rs, d)
        val uri = d?.data ?: return
        if (rs != RESULT_OK) return
        runCatching {
            when (rq) {
                1 -> contentResolver.openOutputStream(uri)!!.use { it.write(prefs.exportJson().toByteArray()) }
                2 -> { val t = contentResolver.openInputStream(uri)!!.use { String(it.readBytes()) }; msg(prefs.importJson(t)) }
                3 -> contentResolver.openOutputStream(uri)!!.use { Backup.write(it, prefs, LayoutRepo(this, prefs).json(prefs.columns * 6)) }
                4 -> { msg(contentResolver.openInputStream(uri)!!.use { Backup.read(it, prefs) { j -> LayoutRepo(this, prefs).restoreJson(j) } }) }
                8 -> Fonts.import(this, uri).getOrThrow()
                5, 6, 7 -> setWallpaper(uri, when (rq) { 5 -> android.app.WallpaperManager.FLAG_SYSTEM; 6 -> android.app.WallpaperManager.FLAG_LOCK; else -> android.app.WallpaperManager.FLAG_SYSTEM or android.app.WallpaperManager.FLAG_LOCK })
            }
            build()
        }.onFailure { Toast.makeText(this, "${L.t("Gagal")}: ${it.message}", Toast.LENGTH_LONG).show() }
    }

    private fun msg(r: Result<Int>) = Toast.makeText(this, r.fold({ "${L.t("Dipulihkan")}: $it ${L.t("pengaturan")}" }, { e -> "${L.t("Gagal")}: ${e.message}" }), Toast.LENGTH_LONG).show()

    private fun setWallpaper(uri: android.net.Uri, flag: Int) {
        val dm = resources.displayMetrics
        val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)!!.use { android.graphics.BitmapFactory.decodeStream(it, null, o) }
        var sample = 1
        while (o.outWidth / (sample * 2) >= dm.widthPixels * 2 && o.outHeight / (sample * 2) >= dm.heightPixels) sample *= 2
        val bmp = contentResolver.openInputStream(uri)!!.use { android.graphics.BitmapFactory.decodeStream(it, null, android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }) }
            ?: error("Gambar tidak dapat dibaca")
        runCatching { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION); prefs.setStr("wp_last_uri", uri.toString()) }
        val fx = WallpaperFx.process(bmp, prefs.int("wp_blur", 0), prefs.int("wp_dim", 0))
        val prev = android.graphics.Bitmap.createScaledBitmap(fx, 270, (270f * fx.height / fx.width).toInt().coerceAtLeast(1), true)
        AlertDialog.Builder(this).setTitle(L.t("Pratinjau wallpaper"))
            .setView(ImageView(this).apply { setImageBitmap(prev); adjustViewBounds = true })
            .setPositiveButton(L.t("Terapkan")) { _, _ ->
                runCatching { android.app.WallpaperManager.getInstance(this).setBitmap(fx, null, true, flag) }
                    .onSuccess { Toast.makeText(this, L.t("Wallpaper diterapkan"), Toast.LENGTH_SHORT).show() }
                    .onFailure { Toast.makeText(this, "${L.t("Gagal")}: ${it.message}", Toast.LENGTH_LONG).show() }
            }.setNegativeButton(L.t("Batal"), null).show()
    }

    private fun slider(p: LinearLayout, label: String, key: String, lo: Int, hi: Int, def: Int) {
        text("${L.t(label)}: ${prefs.int(key, def)}", 13f, "#F5F0FC", p)
        p.addView(SeekBar(this).apply {
            this.max = hi - lo; progress = prefs.int(key, def) - lo; tint()
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(b: SeekBar, v: Int, u: Boolean) { if (u) prefs.setInt(key, v + lo) }
                override fun onStartTrackingTouch(b: SeekBar) {}
                override fun onStopTrackingTouch(b: SeekBar) { build() }
            })
        })
    }

    private fun pickImage(rq: Int) = startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), rq)

    private fun diag(p: LinearLayout) {
        val mi = android.app.ActivityManager.MemoryInfo()
        (getSystemService(ACTIVITY_SERVICE) as android.app.ActivityManager).getMemoryInfo(mi)
        val sf = android.os.StatFs(android.os.Environment.getDataDirectory().path)
        val mb = 1024L * 1024
        val rt = Runtime.getRuntime()
        val crash = runCatching { openFileInput("crash.log").use { String(it.readBytes()) } }.getOrDefault("")
        text("${L.t("RAM")}: ${(mi.totalMem - mi.availMem) / mb} / ${mi.totalMem / mb} MB terpakai", 13f, "#B7A9C9", p)
        text("${L.t("Storage")}: ${(sf.totalBytes - sf.availableBytes) / (mb * 1024)} / ${sf.totalBytes / (mb * 1024)} GB", 13f, "#B7A9C9", p)
        text("${L.t("Heap app")}: ${(rt.totalMemory() - rt.freeMemory()) / mb} MB", 13f, "#B7A9C9", p)
        text("${L.t("Uptime proses")}: ${(android.os.SystemClock.elapsedRealtime() - RzzApp.startElapsed) / 1000}s", 13f, "#B7A9C9", p)
        text("Android ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})", 13f, "#B7A9C9", p)
        text(if (crash.isEmpty()) "Crash log: kosong" else "Crash log:\n" + crash.takeLast(600), 12f, "#B7A9C9", p)
        if (crash.isNotEmpty()) button(L.t("Hapus crash log"), p) { deleteFile("crash.log"); build() }
    }

    private fun pinDialog() {
        val e = EditText(this).apply { inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD; hint = L.t("4 digit") }
        AlertDialog.Builder(this).setTitle(L.t("PIN 4 digit")).setView(e)
            .setPositiveButton(L.t("Simpan")) { _, _ ->
                val v = e.text.toString()
                if (v.matches(Regex("\\d{4}"))) { prefs.setPin(v); build() }
                else Toast.makeText(this, L.t("PIN harus 4 digit"), Toast.LENGTH_SHORT).show()
            }.setNegativeButton(L.t("Batal"), null).show()
    }

    private fun SeekBar.tint() { progressTintList = ColorStateList.valueOf(purple); thumbTintList = ColorStateList.valueOf(Color.parseColor("#D4B5FF")) }

    private fun card(title: String, content: (LinearLayout) -> Unit) {
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(16))
            background = GradientDrawable().apply { cornerRadius = dp(20).toFloat(); setColor(Color.parseColor("#1B1229")); setStroke(1, Color.parseColor("#38264C")) }
        }
        text(title, 16f, "#BB86FC", c)
        content(c)
        col.addView(c, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) })
    }
    private fun text(t: String, size: Float, color: String, parent: LinearLayout = col) {
        parent.addView(TextView(this).apply { text = t; textSize = size; setTextColor(Color.parseColor(color)); setPadding(0, dp(4), 0, dp(4)) })
    }
    private fun button(t: String, parent: LinearLayout, click: () -> Unit) {
        parent.addView(Button(this).apply {
            text = t; setTextColor(Color.WHITE); isAllCaps = false
            background = GradientDrawable().apply { cornerRadius = dp(14).toFloat(); setColor(purple) }
            setOnClickListener { click() }
        })
    }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
