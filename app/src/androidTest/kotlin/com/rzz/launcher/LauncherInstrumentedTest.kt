package com.rzz.launcher

import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

@RunWith(AndroidJUnit4::class)
class LauncherInstrumentedTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private lateinit var name: String
    private lateinit var prefs: Prefs

    @Before fun setUp() { name = "rzz_test_" + System.nanoTime(); prefs = Prefs(ctx, name) }

    @Test fun registeredAsHomeLauncher() {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        assertTrue(ctx.packageManager.queryIntentActivities(i, 0).any { it.activityInfo.packageName == "com.rzz.launcher" })
    }

    @Test fun pinIsHashedAndVerified() {
        prefs.setPin("1234")
        assertTrue(prefs.checkPin("1234")); assertFalse(prefs.checkPin("4321"))
        assertFalse(prefs.debugDump().contains("1234"))
        prefs.clearPin(); assertFalse(prefs.hasPin)
    }

    @Test fun settingsPersistAcrossInstances() {
        prefs.columns = 6; prefs.setStyle("home", OsStyle.IOS)
        val again = Prefs(ctx, name)
        assertEquals(6, again.columns); assertEquals(OsStyle.IOS, again.style("home"))
    }

    @Test fun layoutPersistsInRoom() {
        val repo = LayoutRepo(ctx, prefs)
        val l = HomeLayout(); l.place("a", 0); l.place("b", 0); l.createFolder("a", "b", "F", "id"); l.addPage()
        repo.save(l)
        val back = repo.load(24)!!
        assertEquals(l.toJson(), back.toJson())
    }

    @Test fun legacyLayoutIsMigratedToRoom() {
        val l = HomeLayout(); l.place("legacy.pkg", 0)
        prefs.setStr("layout", l.toJson())
        val repo = LayoutRepo(ctx, prefs)
        repo.save(HomeLayout().also { it.pages.clear(); it.pages.add(mutableListOf()) })
        val migrated = repo.loadOrMigrate(24)
        assertNotNull(migrated)
    }

    @Test fun zipBackupRoundTripExcludesPin() {
        prefs.columns = 5; prefs.setPin("9876")
        val out = ByteArrayOutputStream(); Backup.write(out, prefs, "{\"version\":1,\"pages\":[[]]}")
        prefs.columns = 4
        var restoredLayout: String? = null
        assertTrue(Backup.read(ByteArrayInputStream(out.toByteArray()), prefs) { restoredLayout = it }.isSuccess)
        assertEquals(5, prefs.columns); assertNotNull(restoredLayout)
        assertFalse(String(out.toByteArray(), Charsets.ISO_8859_1).contains("9876"))
    }

    @Test fun invalidBackupRejected() { assertTrue(Backup.read(ByteArrayInputStream(ByteArray(10)), prefs).isFailure) }

    @Test fun perfProfileResolvesManually() {
        prefs.setStr("perf", "performance"); assertEquals(0L, PerfProfile.resolve(ctx, prefs).animMs)
        prefs.setStr("perf", "visual"); assertTrue(PerfProfile.resolve(ctx, prefs).animMs > 0)
        prefs.setStr("perf", "lowram"); assertFalse(PerfProfile.resolve(ctx, prefs).cacheIcons)
    }

    @Test fun languageSwitchTranslates() {
        prefs.setStr("lang", "id"); L.sync(prefs); assertEquals("Layar Kunci", L.t("Lockscreen")); assertEquals("Batal", L.t("Cancel").let { L.t(it) })
        prefs.setStr("lang", "en"); L.sync(prefs); assertEquals("Cancel", L.t("Batal"))
    }

    @Test fun wallpaperFxBlursAndDims() {
        val b = android.graphics.Bitmap.createBitmap(64, 64, android.graphics.Bitmap.Config.ARGB_8888)
        for (x in 0 until 64) for (y in 0 until 64) b.setPixel(x, y, if ((x / 8 + y / 8) % 2 == 0) android.graphics.Color.WHITE else android.graphics.Color.BLACK)
        val out = WallpaperFx.process(b, 80, 50)
        assertEquals(64, out.width)
        assertNotEquals(b.getPixel(7, 7), out.getPixel(7, 7))
    }
}
