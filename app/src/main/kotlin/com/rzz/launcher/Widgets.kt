package com.rzz.launcher

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout

class WidgetController(private val act: Activity, private val prefs: Prefs, private val container: LinearLayout) {
    private val host = AppWidgetHost(act, 1024)
    private val mgr = AppWidgetManager.getInstance(act)
    private var pending = -1

    fun start() = host.startListening()
    fun stop() = runCatching { host.stopListening() }

    fun ids(): List<Int> = prefs.str("widgets", "").split(",").mapNotNull { it.toIntOrNull() }
    private fun saveIds(l: List<Int>) = prefs.setStr("widgets", l.joinToString(","))

    fun pick() {
        val pm = act.packageManager
        val list = mgr.installedProviders.sortedBy { it.loadLabel(pm).lowercase() }
        if (list.isEmpty()) { android.widget.Toast.makeText(act, L.t("Tidak ada widget terpasang"), android.widget.Toast.LENGTH_SHORT).show(); return }
        AlertDialog.Builder(act).setTitle(L.t("Pilih widget"))
            .setItems(list.map { it.loadLabel(pm) + " (" + it.provider.packageName + ")" }.toTypedArray()) { _, i -> begin(list[i]) }.show()
    }

    private fun begin(p: AppWidgetProviderInfo) {
        val id = host.allocateAppWidgetId()
        pending = id
        if (mgr.bindAppWidgetIdIfAllowed(id, p.provider)) configureOrAdd(id)
        else act.startActivityForResult(Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, p.provider), RQ_BIND)
    }

    private fun configureOrAdd(id: Int) {
        val info = mgr.getAppWidgetInfo(id)
        if (info?.configure != null) host.startAppWidgetConfigureActivityForResult(act, id, 0, RQ_CONFIG, null) else add(id)
    }

    private fun add(id: Int) { saveIds(ids() + id); pending = -1; render() }

    fun onResult(rq: Int, rs: Int): Boolean {
        if (rq != RQ_BIND && rq != RQ_CONFIG) return false
        if (rs == Activity.RESULT_OK) { if (rq == RQ_BIND) configureOrAdd(pending) else add(pending) }
        else { host.deleteAppWidgetId(pending); pending = -1 }
        return true
    }

    fun remove(id: Int) { host.deleteAppWidgetId(id); saveIds(ids() - id); render() }

    fun render() {
        container.removeAllViews()
        val d = act.resources.displayMetrics.density
        for (id in ids()) {
            val info = mgr.getAppWidgetInfo(id) ?: continue
            val h = prefs.int("wh_$id", 180)
            val v = host.createView(act, id, info).apply { setAppWidget(id, info) }
            mgr.updateAppWidgetOptions(id, Bundle().apply {
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, h)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, h)
            })
            v.setOnLongClickListener { menu(id); true }
            container.addView(v, LinearLayout.LayoutParams(-1, (h * d).toInt()))
        }
        container.visibility = if (container.childCount == 0) View.GONE else View.VISIBLE
    }

    private fun menu(id: Int) {
        AlertDialog.Builder(act).setItems(arrayOf(L.t("Ukuran kecil"), L.t("Ukuran sedang"), L.t("Ukuran besar"), L.t("Hapus widget"))) { _, w ->
            when (w) { 0 -> prefs.setInt("wh_$id", 110); 1 -> prefs.setInt("wh_$id", 180); 2 -> prefs.setInt("wh_$id", 260); 3 -> { remove(id); return@setItems } }
            render()
        }.show()
    }

    companion object { const val RQ_BIND = 11; const val RQ_CONFIG = 12 }
}
