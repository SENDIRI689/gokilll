package com.rzz.launcher

import android.app.Activity
import android.app.AlertDialog
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Outline
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.DragEvent
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.*
import kotlin.math.abs

class HomeActivity : Activity() {
    private class App(val label: String, val pkg: String, val intent: Intent, val icon: Drawable)

    private lateinit var prefs: Prefs
    private lateinit var repo: LayoutRepo
    private lateinit var root: LinearLayout
    private lateinit var search: EditText
    private lateinit var homeGrid: GridView
    private lateinit var drawerGrid: GridView
    private lateinit var dockRow: LinearLayout
    private lateinit var dropBar: LinearLayout
    private lateinit var pageLabel: TextView
    private var all = listOf<App>()
    private var shown = listOf<App>()
    private var layout = HomeLayout()
    private var cur = 0
    private var drawerOpen = false
    private var eff = PerfProfile.Eff(0, true)
    private var tf: android.graphics.Typeface? = null
    private var pendingIconPkg: String? = null
    private val iconCache = HashMap<String, Drawable?>()
    private lateinit var widgetBox: LinearLayout
    private lateinit var widgets: WidgetController

    private val receiver = object : BroadcastReceiver() { override fun onReceive(c: Context, i: Intent) = reload() }

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        prefs = Prefs(this); L.sync(prefs); repo = LayoutRepo(this, prefs)
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), dp(40), dp(12), dp(16)) }

        val top = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        search = EditText(this).apply { hint = L.t("Cari aplikasi"); maxLines = 1; inputType = android.text.InputType.TYPE_CLASS_TEXT }
        top.addView(search, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(icon("\u2630") { toggleDrawer() }); top.addView(icon("\u2699") { startActivity(Intent(this, SettingsActivity::class.java)) })

        val header = LinearLayout(this).apply { gravity = Gravity.CENTER }
        pageLabel = TextView(this).apply { textSize = 13f; gravity = Gravity.CENTER }
        header.addView(icon("\u25C0") { gotoPage(cur - 1) }); header.addView(pageLabel, LinearLayout.LayoutParams(0, -2, 1f)); header.addView(icon("\u25B6") { gotoPage(cur + 1) })
        header.addView(icon("+") { cur = layout.addPage(); save(); refresh() })
        header.addView(icon("\u2212") { if (layout.removePage(cur)) { cur = cur.coerceAtMost(layout.pages.lastIndex); save(); refresh() } else toast("Hanya halaman kosong yang bisa dihapus") })

        header.addView(icon("\u25A3") { widgets.pick() })
        header.addView(icon("\uD83C\uDFAE") { gamingDialog() })
        header.addView(icon("\u29C9") { recentsDialog() })
        header.addView(icon("\u26A1") { CenterUi.showControl(this) })
        header.addView(icon("\uD83D\uDD14") { CenterUi.showNotifications(this) })
        widgetBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; visibility = View.GONE }
        widgets = WidgetController(this, prefs, widgetBox)
        homeGrid = GridView(this).apply { selector = android.graphics.drawable.ColorDrawable(0); verticalSpacing = dp(16) }
        drawerGrid = GridView(this).apply { selector = android.graphics.drawable.ColorDrawable(0); verticalSpacing = dp(16); visibility = View.GONE }
        val frame = FrameLayout(this).apply { addView(homeGrid, -1, -1); addView(drawerGrid, -1, -1) }

        dropBar = LinearLayout(this).apply { visibility = View.GONE }
        for ((label, act) in listOf("\u25C0 Halaman" to "prev", "\u2716 Hapus dari Home" to "remove", "Halaman \u25B6" to "next"))
            dropBar.addView(TextView(this).apply {
                text = label; gravity = Gravity.CENTER; setPadding(dp(8), dp(14), dp(8), dp(14)); setTextColor(Color.WHITE); textSize = 12f
                background = GradientDrawable().apply { cornerRadius = dp(12).toFloat(); setColor(Color.parseColor("#7136C8")) }
                setOnDragListener { _, e -> if (e.action == DragEvent.ACTION_DROP) { dropAction(act, dragged(e)); true } else e.action == DragEvent.ACTION_DRAG_STARTED }
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) })

        dockRow = LinearLayout(this).apply { gravity = Gravity.CENTER; setPadding(dp(8), dp(10), dp(8), dp(10)) }
        root.addView(top); root.addView(header); root.addView(widgetBox, LinearLayout.LayoutParams(-1, -2)); root.addView(frame, LinearLayout.LayoutParams(-1, 0, 1f)); root.addView(dropBar); root.addView(dockRow)
        setContentView(root)
        widgets.render()
        SetupWizard.maybeShow(this, prefs) { reload() }

        search.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(e: Editable?) { if (!e.isNullOrEmpty() && !drawerOpen) toggleDrawer(); refresh() }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
        drawerGrid.setOnItemClickListener { _, _, p, _ -> launch(shown[p]) }
        drawerGrid.setOnItemLongClickListener { _, _, p, _ -> drawerMenu(shown[p]); true }

        val gd = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(a: MotionEvent?, b: MotionEvent, vx: Float, vy: Float): Boolean {
                if (a == null) return false
                val dx = b.x - a.x; val dy = b.y - a.y
                if (abs(dx) > abs(dy) && abs(dx) > dp(80)) gotoPage(if (vx < 0) cur + 1 else cur - 1)
                else if (abs(dy) > dp(100)) runAction(prefs.str(if (dy < 0) "g_up" else "g_down", if (dy < 0) "drawer" else "notif"))
                return false
            }
            override fun onDoubleTap(e: MotionEvent): Boolean { runAction(prefs.str("g_double", "none")); return false }
        })
        homeGrid.setOnTouchListener { _, e -> gd.onTouchEvent(e); false }
        homeGrid.setOnDragListener { _, e ->
            when (e.action) {
                DragEvent.ACTION_DRAG_STARTED -> { dropBar.visibility = View.VISIBLE; true }
                DragEvent.ACTION_DRAG_ENDED -> { dropBar.visibility = View.GONE; true }
                DragEvent.ACTION_DROP -> { dragged(e)?.let { layout.moveApp(it, cur).also { ok -> if (!ok) layout.place(it, cur) }; save(); refresh() }; true }
                else -> true
            }
        }
        registerReceiver(screenOff, IntentFilter(Intent.ACTION_SCREEN_OFF))
        registerReceiver(receiver, IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED); addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED); addDataScheme("package")
        })
    }

    override fun onStart() { super.onStart(); runCatching { widgets.start() } }
    override fun onStop() { widgets.stop(); super.onStop() }
    @Deprecated("result") override fun onActivityResult(rq: Int, rs: Int, d: Intent?) {
        super.onActivityResult(rq, rs, d)
        if (rq == 21 && rs == RESULT_OK) { val u = d?.data; val p = pendingIconPkg; if (u != null && p != null) saveIcon(u, p) } else widgets.onResult(rq, rs)
    }
    private fun runAction(a: String) = when (a) {
        "drawer" -> toggleDrawer()
        "notif" -> CenterUi.showNotifications(this)
        "control" -> CenterUi.showControl(this)
        "settings" -> startActivity(Intent(this, SettingsActivity::class.java))
        "gaming" -> gamingDialog()
        "recents" -> recentsDialog()
        "float" -> if (Settings.canDrawOverlays(this)) startService(Intent(this, FloatingService::class.java).setAction("add").putExtra("kind", "apps"))
                   else startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        else -> Unit
    }
    private val screenOff = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) { if (prefs.bool("lock_enabled", false) && prefs.hasPin) LockState.locked = true }
    }
    override fun onResume() {
        super.onResume(); reload()
        if (prefs.bool("lock_enabled", false) && prefs.hasPin && LockState.locked) startActivity(Intent(this, LockActivity::class.java))
    }
    override fun onDestroy() { unregisterReceiver(receiver); unregisterReceiver(screenOff); super.onDestroy() }
    override fun onNewIntent(intent: Intent?) { super.onNewIntent(intent); search.setText(""); if (drawerOpen) toggleDrawer() }
    @Deprecated("Home has no back target") override fun onBackPressed() { if (search.text.isNotEmpty()) search.setText("") else if (drawerOpen) toggleDrawer() }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
    private fun icon(t: String, click: () -> Unit) = TextView(this).apply {
        text = t; textSize = 22f; setPadding(dp(12), dp(4), dp(12), dp(4)); setTextColor(Color.WHITE); setOnClickListener { click() }
    }
    private fun dragged(e: DragEvent): String? = e.clipData?.getItemAt(0)?.text?.toString()?.removePrefix("app:")
    private fun save() { repo.save(layout) }
    private fun gotoPage(i: Int) {
        if (i !in layout.pages.indices || i == cur) return
        if (eff.animMs > 0) homeGrid.animate().alpha(0f).setDuration(eff.animMs / 2).withEndAction {
            cur = i; refresh(); homeGrid.animate().alpha(1f).setDuration(eff.animMs / 2).start()
        }.start() else { cur = i; refresh() }
    }
    private fun toggleDrawer() {
        drawerOpen = !drawerOpen
        drawerGrid.visibility = if (drawerOpen) View.VISIBLE else View.GONE
        homeGrid.visibility = if (drawerOpen) View.GONE else View.VISIBLE
        if (!drawerOpen) search.setText("")
        refresh()
    }
    private fun launch(a: App) = runCatching {
        if (prefs.bool("haptic", true)) homeGrid.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
        if (prefs.bool("touch_sound", false)) homeGrid.playSoundEffect(android.view.SoundEffectConstants.CLICK)
        startActivity(a.intent)
    }.onFailure { toast("Tidak dapat membuka aplikasi") }
    private fun byPkg(p: String) = all.firstOrNull { it.pkg == p }

    private fun dropAction(act: String, pkg: String?) {
        pkg ?: return
        when (act) {
            "remove" -> layout.remove(pkg)
            "prev" -> if (cur > 0 && layout.moveApp(pkg, cur - 1)) cur-- else toast("Tidak bisa dipindah")
            "next" -> { if (cur == layout.pages.lastIndex) layout.addPage(); if (layout.moveApp(pkg, cur + 1)) cur++ else toast("Tidak bisa dipindah") }
        }
        save(); refresh()
    }

    private fun dropOnItem(item: HomeItem, pkg: String?) {
        pkg ?: return
        when (item) {
            is HomeItem.AppRef -> if (item.pkg != pkg) { if (!layout.contains(pkg)) layout.place(pkg, cur); layout.createFolder(item.pkg, pkg, "Folder") }
            is HomeItem.Folder -> layout.moveIntoFolder(pkg, item.id)
        }
        save(); refresh()
    }

    private fun drawerMenu(a: App) {
        val pinned = a.pkg in prefs.dock
        val items = arrayOf(L.t("Ganti ikon"), L.t("Reset ikon"), L.t("Tambah ke Home"), if (pinned) L.t("Lepas dari Dock") else L.t("Pasang di Dock"), L.t("Sembunyikan"), L.t("Info aplikasi"), L.t("Copot pemasangan"))
        AlertDialog.Builder(this).setTitle(a.label).setItems(items) { _, w ->
            when (w) {
                0 -> pickIcon(a.pkg)
                1 -> { java.io.File(filesDir, "icons/${a.pkg}.png").delete(); iconCache.remove(a.pkg) }
                2 -> if (layout.place(a.pkg, cur)) { save(); toast("${L.t("Ditambahkan ke halaman")} ${cur + 1}") } else toast("Halaman penuh")
                3 -> if (pinned) prefs.dock = prefs.dock - a.pkg else if (prefs.dock.size >= 5) toast("Dock penuh (maks 5)") else prefs.dock = prefs.dock + a.pkg
                4 -> prefs.hidden = prefs.hidden + a.pkg
                5 -> startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${a.pkg}")))
                6 -> startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:${a.pkg}")))
            }
            refresh()
        }.show()
    }

    private fun folderDialog(f: HomeItem.Folder) {
        val names = f.apps.map { byPkg(it)?.label ?: it }.toTypedArray()
        AlertDialog.Builder(this).setTitle(f.name).setItems(names) { _, i ->
            val pkg = f.apps[i]
            AlertDialog.Builder(this).setTitle(names[i]).setItems(arrayOf(L.t("Buka"), L.t("Keluarkan dari folder"))) { _, w ->
                if (w == 0) byPkg(pkg)?.let { launch(it) } else if (layout.moveOutOfFolder(pkg, f.id, cur)) { save(); refresh() } else toast("Halaman penuh")
            }.show()
        }.setNeutralButton(L.t("Ubah nama")) { _, _ ->
            val e = EditText(this).apply { setText(f.name) }
            AlertDialog.Builder(this).setTitle(L.t("Nama folder")).setView(e).setPositiveButton(L.t("Simpan")) { _, _ ->
                if (e.text.isNotBlank()) { layout.renameFolder(f.id, e.text.toString().trim()); save(); refresh() }
            }.setNegativeButton(L.t("Batal"), null).show()
        }.setNegativeButton(L.t("Hapus folder")) { _, _ -> layout.deleteFolder(f.id); save(); refresh() }.show()
    }

    private fun reload() {
        tf = Fonts.load(this)
        iconCache.clear()
        IconPacks.ensure(this, prefs.str("icon_pack", ""))
        eff = PerfProfile.resolve(this, prefs)
        if (!eff.cacheIcons) iconCache.clear()
        search.typeface = tf ?: android.graphics.Typeface.DEFAULT
        val pm = packageManager
        val q = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        all = pm.queryIntentActivities(q, 0).filter { it.activityInfo.packageName != packageName }
            .mapNotNull {
                val li = pm.getLaunchIntentForPackage(it.activityInfo.packageName) ?: return@mapNotNull null
                App(it.loadLabel(pm).toString(), it.activityInfo.packageName, li, it.loadIcon(pm))
            }.distinctBy { it.pkg }.sortedBy { it.label.lowercase() }
        val cap = prefs.columns * 6
        layout = repo.loadOrMigrate(cap) ?: HomeLayout(cap).also { l -> all.take(8).forEach { l.place(it.pkg, 0) } }
        val installed = all.map { it.pkg }.toSet()
        layout.pages.flatten().flatMap { if (it is HomeItem.AppRef) listOf(it.pkg) else (it as HomeItem.Folder).apps }
            .filter { it !in installed }.forEach { layout.remove(it) }
        cur = cur.coerceIn(0, layout.pages.lastIndex)
        save(); refresh()
    }

    private fun refresh() {
        val hs = prefs.style("home"); val ds = prefs.style("drawer")
        root.setBackgroundColor(hs.bgColor)
        search.setTextColor(ds.textColor); search.setHintTextColor(ds.textColor and 0x00FFFFFF or 0x88000000.toInt())
        search.background = GradientDrawable().apply { cornerRadius = dp(ds.corner).toFloat(); setColor(ds.accentColor and 0x00FFFFFF or 0x33000000) }
        search.setPadding(dp(16), dp(10), dp(16), dp(10))
        pageLabel.setTextColor(hs.textColor); pageLabel.text = "${L.t("Halaman")} ${cur + 1} / ${layout.pages.size}"
        val qy = search.text.toString().trim().lowercase()
        shown = all.filter { (qy.isNotEmpty() || it.pkg !in prefs.hidden) && it.label.lowercase().contains(qy) }
        drawerGrid.numColumns = prefs.columns; homeGrid.numColumns = prefs.columns
        drawerGrid.adapter = object : BaseAdapter() {
            override fun getCount() = shown.size
            override fun getItem(p: Int) = shown[p]
            override fun getItemId(p: Int) = p.toLong()
            override fun getView(p: Int, cv: View?, parent: ViewGroup) = iconView(iconFor(shown[p]), shown[p].label, hs, prefs.showLabels)
        }
        val items = layout.pages[cur].toList()
        homeGrid.adapter = object : BaseAdapter() {
            override fun getCount() = items.size
            override fun getItem(p: Int) = items[p]
            override fun getItemId(p: Int) = p.toLong()
            override fun getView(p: Int, cv: View?, parent: ViewGroup): View {
                val it = items[p]
                val v = when (it) {
                    is HomeItem.AppRef -> byPkg(it.pkg)?.let { a -> iconView(iconFor(a), a.label, hs, prefs.showLabels) } ?: View(this@HomeActivity)
                    is HomeItem.Folder -> folderView(it, hs)
                }
                v.setOnDragListener { _, e -> if (e.action == DragEvent.ACTION_DROP) { dropOnItem(it, dragged(e)); true } else e.action == DragEvent.ACTION_DRAG_STARTED }
                return v
            }
        }
        homeGrid.setOnItemClickListener { _, _, p, _ ->
            when (val it = items[p]) { is HomeItem.AppRef -> byPkg(it.pkg)?.let { a -> launch(a) }; is HomeItem.Folder -> folderDialog(it) }
        }
        homeGrid.setOnItemLongClickListener { _, v, p, _ ->
            when (val it = items[p]) {
                is HomeItem.AppRef -> v.startDragAndDrop(ClipData.newPlainText("rzz", "app:${it.pkg}"), View.DragShadowBuilder(v), null, 0)
                is HomeItem.Folder -> folderDialog(it)
            }
            true
        }
        widgetBox.visibility = if (cur == 0 && widgetBox.childCount > 0) View.VISIBLE else View.GONE
        buildDock(hs)
    }

    private fun buildDock(hs: OsStyle) {
        dockRow.removeAllViews()
        dockRow.background = GradientDrawable().apply { cornerRadius = dp(hs.corner + 6).toFloat(); setColor(hs.accentColor and 0x00FFFFFF or 0x22000000) }
        val pinned = prefs.dock.mapNotNull { byPkg(it) }
        dockRow.visibility = if (pinned.isEmpty()) View.GONE else View.VISIBLE
        for (a in pinned) dockRow.addView(iconView(iconFor(a), a.label, hs, false).also {
            it.setOnClickListener { launch(a) }; it.setOnLongClickListener { drawerMenu(a); true }
        }, LinearLayout.LayoutParams(0, -2, 1f))
    }

    private fun roundOutline(r: Float) = object : ViewOutlineProvider() {
        override fun getOutline(v: View, o: Outline) { o.setRoundRect(0, 0, v.width, v.height, r) }
    }

    private fun iconView(d: Drawable, label: String, hs: OsStyle, showLabel: Boolean): View {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
        val size = dp(prefs.iconSizeDp)
        box.addView(ImageView(this).apply { setImageDrawable(d); outlineProvider = roundOutline(radiusFor(size, hs)); clipToOutline = true }, LinearLayout.LayoutParams(size, size))
        if (showLabel) box.addView(TextView(this).apply {
            text = label; setTextColor(hs.textColor); textSize = 11f; tf?.let { typeface = it }; maxLines = 1; gravity = Gravity.CENTER; ellipsize = TextUtils.TruncateAt.END
        })
        return box
    }

    private fun folderView(f: HomeItem.Folder, hs: OsStyle): View {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
        val size = dp(prefs.iconSizeDp)
        box.addView(TextView(this).apply {
            text = "\uD83D\uDCC1 ${f.apps.size}"; gravity = Gravity.CENTER; setTextColor(hs.textColor); textSize = 16f
            background = GradientDrawable().apply { cornerRadius = radiusFor(size, hs); setColor(hs.accentColor and 0x00FFFFFF or 0x55000000) }
        }, LinearLayout.LayoutParams(size, size))
        box.addView(TextView(this).apply { text = f.name; setTextColor(hs.textColor); textSize = 11f; tf?.let { typeface = it }; maxLines = 1; gravity = Gravity.CENTER; ellipsize = TextUtils.TruncateAt.END })
        return box
    }

    private fun radiusFor(size: Int, hs: OsStyle): Float = when (prefs.str("icon_shape", "style")) {
        "circle" -> size / 2f
        "square" -> dp(4).toFloat()
        else -> size * hs.corner / 100f * 1.6f
    }

    private fun loadCustom(pkg: String): Drawable? {
        val f = java.io.File(filesDir, "icons/$pkg.png")
        return if (f.exists()) android.graphics.BitmapFactory.decodeFile(f.path)?.let { android.graphics.drawable.BitmapDrawable(resources, it) } else null
    }
    private fun resolveIcon(a: App): Drawable? = loadCustom(a.pkg) ?: IconPacks.drawableFor(a.intent.component)
    private fun iconFor(a: App): Drawable =
        (if (eff.cacheIcons) iconCache.getOrPut(a.pkg) { resolveIcon(a) } else resolveIcon(a)) ?: a.icon

    private fun pickIcon(pkg: String) {
        pendingIconPkg = pkg
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), 21)
    }

    private fun saveIcon(uri: Uri, pkg: String) = runCatching {
        val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)!!.use { android.graphics.BitmapFactory.decodeStream(it, null, o) }
        var s = 1; while (o.outWidth / (s * 2) >= 256 && o.outHeight / (s * 2) >= 256) s *= 2
        val bmp = contentResolver.openInputStream(uri)!!.use { android.graphics.BitmapFactory.decodeStream(it, null, android.graphics.BitmapFactory.Options().apply { inSampleSize = s }) }!!
        val sq = android.graphics.Bitmap.createScaledBitmap(bmp, 192, 192, true)
        java.io.File(filesDir, "icons").mkdirs()
        java.io.File(filesDir, "icons/$pkg.png").outputStream().use { sq.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        iconCache.remove(pkg); refresh()
    }.onFailure { toast("Gagal: ${it.message}") }

    private fun gamingDialog() {
        val pm = packageManager
        val auto = all.filter { runCatching { pm.getApplicationInfo(it.pkg, 0).category == android.content.pm.ApplicationInfo.CATEGORY_GAME }.getOrDefault(false) }.map { it.pkg }
        val chosen = prefs.str("games", "").split(",").filter { it.isNotEmpty() }
        val games = (chosen + auto).distinct().mapNotNull { byPkg(it) }
        AlertDialog.Builder(this).setTitle("${L.t("RZZ Gaming Space")} (${games.size})")
            .setItems(if (games.isEmpty()) arrayOf(L.t("Belum ada game")) else games.map { it.label }.toTypedArray()) { _, i -> if (games.isNotEmpty()) launch(games[i]) }
            .setNeutralButton(L.t("Kelola")) { _, _ ->
                val checked = BooleanArray(all.size) { all[it].pkg in chosen }
                AlertDialog.Builder(this).setTitle(L.t("Tandai sebagai game"))
                    .setMultiChoiceItems(all.map { it.label }.toTypedArray(), checked) { _, i, c -> checked[i] = c }
                    .setPositiveButton(L.t("Simpan")) { _, _ -> prefs.setStr("games", all.filterIndexed { i, _ -> checked[i] }.joinToString(",") { it.pkg }) }
                    .setNegativeButton(L.t("Batal"), null).show()
            }.setNegativeButton(L.t("Tutup"), null).show()
    }

    private fun usageGranted(): Boolean {
        val ops = getSystemService(Context.APP_OPS_SERVICE) as android.app.AppOpsManager
        return ops.checkOpNoThrow(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), packageName) == android.app.AppOpsManager.MODE_ALLOWED
    }

    private fun recentsDialog() {
        if (!usageGranted()) {
            AlertDialog.Builder(this).setTitle(L.t("Recent Apps")).setMessage(L.t("Butuh izin Akses penggunaan. Android tidak mengizinkan launcher biasa membaca daftar recents sistem, jadi daftar ini dibuat dari statistik penggunaan."))
                .setPositiveButton(L.t("Buka pengaturan")) { _, _ -> startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }.setNegativeButton(L.t("Batal"), null).show(); return
        }
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as android.app.usage.UsageStatsManager
        val now = System.currentTimeMillis()
        val rec = usm.queryUsageStats(android.app.usage.UsageStatsManager.INTERVAL_DAILY, now - 3L * 24 * 3600 * 1000, now)
            .filter { it.lastTimeUsed > 0 }.sortedByDescending { it.lastTimeUsed }.mapNotNull { byPkg(it.packageName) }.distinctBy { it.pkg }.take(12)
        AlertDialog.Builder(this).setTitle(L.t("Aplikasi terakhir dipakai"))
            .setItems(if (rec.isEmpty()) arrayOf(L.t("Belum ada data")) else rec.map { it.label }.toTypedArray()) { _, i -> if (rec.isNotEmpty()) launch(rec[i]) }
            .setNegativeButton(L.t("Tutup"), null).show()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
