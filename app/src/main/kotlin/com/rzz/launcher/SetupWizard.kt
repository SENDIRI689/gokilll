package com.rzz.launcher

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.provider.Settings

object SetupWizard {
    fun maybeShow(act: Activity, prefs: Prefs, done: () -> Unit) {
        if (prefs.bool("setup_done", false)) return
        step1(act, prefs, done)
    }

    private fun step1(act: Activity, p: Prefs, done: () -> Unit) {
        AlertDialog.Builder(act).setCancelable(false).setTitle(L.t("Selamat datang di RZZ Launcher (1/4)"))
            .setMessage(L.t("Jadikan RZZ launcher default agar tombol Home membuka RZZ. Ini dilakukan sendiri oleh Anda di pengaturan Android; RZZ tidak mengubah keamanan sistem."))
            .setPositiveButton(L.t("Buka pengaturan")) { _, _ -> act.startActivity(Intent(Settings.ACTION_HOME_SETTINGS)); step2(act, p, done) }
            .setNegativeButton(L.t("Lewati")) { _, _ -> step2(act, p, done) }.show()
    }

    private fun step2(act: Activity, p: Prefs, done: () -> Unit) {
        val st = OsStyle.values()
        AlertDialog.Builder(act).setCancelable(false).setTitle(L.t("Pilih tampilan (2/4)"))
            .setItems(st.map { it.label }.toTypedArray()) { _, i -> OsStyle.components.forEach { c -> p.setStyle(c, st[i]) }; step3(act, p, done) }
            .setNegativeButton(L.t("Lewati")) { _, _ -> step3(act, p, done) }.show()
    }

    private fun step3(act: Activity, p: Prefs, done: () -> Unit) {
        AlertDialog.Builder(act).setCancelable(false).setTitle(L.t("Kolom grid (3/4)"))
            .setItems(arrayOf("4 kolom", "5 kolom", "6 kolom")) { _, i -> p.columns = 4 + i; step4(act, p, done) }
            .setNegativeButton(L.t("Lewati")) { _, _ -> step4(act, p, done) }
            .setOnCancelListener { step4(act, p, done) }.show()
    }

    private fun step4(act: Activity, p: Prefs, done: () -> Unit) {
        AlertDialog.Builder(act).setCancelable(false).setTitle(L.t("Izin & fitur opsional (4/4)"))
            .setMessage(L.t("Akses Usage, Notification Access, dan overlay hanya diperlukan untuk fitur terkait. Akses notifikasi dan overlay dapat dilewati. Shizuku sepenuhnya opsional; RZZ tetap berjalan tanpa Shizuku."))
            .setItems(arrayOf(L.t("Kelola RZZ Permissions"), L.t("Shizuku Integration (opsional)"), L.t("Lanjutkan tanpa mengaktifkan izin opsional"))) { _, choice ->
                finish(p, done)
                when (choice) {
                    0 -> act.startActivity(Intent(act, PermissionsActivity::class.java))
                    1 -> act.startActivity(Intent(act, ShizukuIntegrationActivity::class.java))
                }
            }.show()
    }

    private fun finish(p: Prefs, done: () -> Unit) { p.setBool("setup_done", true); done() }
}
