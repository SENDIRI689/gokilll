package com.rzz.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.drawable.Drawable
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

/** Supports ADW/Nova-style icon packs (appfilter.xml mapping ComponentInfo{pkg/class} -> drawable). */
object IconPacks {
    data class Pack(val pkg: String, val label: String)
    private val actions = listOf("org.adw.launcher.THEMES", "com.novalauncher.THEME", "org.adw.launcher.icons.ACTION_PICK_ICON", "com.anddoes.launcher.THEME")
    private var loaded: String? = null
    private var res: Resources? = null
    private var pkgName = ""
    private val map = HashMap<String, String>()

    fun list(c: Context): List<Pack> {
        val pm = c.packageManager
        return actions.flatMap { a -> pm.queryIntentActivities(Intent(a), 0) }
            .map { Pack(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
            .distinctBy { it.pkg }.sortedBy { it.label.lowercase() }
    }

    @Synchronized fun ensure(c: Context, pkg: String) {
        if (pkg == loaded) return
        loaded = pkg; map.clear(); res = null; pkgName = pkg
        if (pkg.isEmpty()) return
        runCatching {
            val pc = c.createPackageContext(pkg, 0)
            res = pc.resources
            val id = pc.resources.getIdentifier("appfilter", "xml", pkg)
            val parser: XmlPullParser = if (id != 0) pc.resources.getXml(id)
            else XmlPullParserFactory.newInstance().newPullParser().also { it.setInput(pc.assets.open("appfilter.xml"), "UTF-8") }
            val rx = Regex("ComponentInfo\\{([^}]+)\\}")
            var ev = parser.eventType
            while (ev != XmlPullParser.END_DOCUMENT) {
                if (ev == XmlPullParser.START_TAG && parser.name == "item") {
                    val comp = parser.getAttributeValue(null, "component")
                    val d = parser.getAttributeValue(null, "drawable")
                    if (comp != null && d != null) rx.find(comp)?.groupValues?.get(1)?.let { map.putIfAbsent(it, d) }
                }
                ev = parser.next()
            }
        }.onFailure { map.clear(); res = null }
    }

    @Synchronized fun drawableFor(cn: ComponentName?): Drawable? {
        val r = res ?: return null
        cn ?: return null
        val name = map["${cn.packageName}/${cn.className}"] ?: return null
        val id = r.getIdentifier(name, "drawable", pkgName).takeIf { it != 0 } ?: r.getIdentifier(name, "mipmap", pkgName)
        return if (id != 0) runCatching { r.getDrawable(id, null) }.getOrNull() else null
    }
}
