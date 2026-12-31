package com.rzz.launcher

import org.json.JSONObject
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object Backup {
    private const val MAX = 5L * 1024 * 1024

    fun write(out: OutputStream, prefs: Prefs, layoutJson: String? = null) {
        ZipOutputStream(out).use { z ->
            z.putNextEntry(ZipEntry("manifest.json"))
            z.write(JSONObject().put("app", "com.rzz.launcher").put("format", 1).put("created", System.currentTimeMillis()).toString().toByteArray())
            z.closeEntry()
            z.putNextEntry(ZipEntry("config.json"))
            z.write(prefs.exportJson().toByteArray())
            z.closeEntry()
            if (layoutJson != null) { z.putNextEntry(ZipEntry("layout.json")); z.write(layoutJson.toByteArray()); z.closeEntry() }
        }
    }

    fun read(input: InputStream, prefs: Prefs, onLayout: ((String) -> Unit)? = null): Result<Int> = runCatching {
        var manifest: String? = null; var config: String? = null; var layout: String? = null
        ZipInputStream(input).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                val bos = java.io.ByteArrayOutputStream(); val buf = ByteArray(8192)
                while (true) { val n = z.read(buf); if (n < 0) break; bos.write(buf, 0, n); require(bos.size() <= MAX) { "Entri terlalu besar" } }
                val bytes = bos.toByteArray()
                require(bytes.size <= MAX) { "Entri terlalu besar" }
                when (e.name) { "manifest.json" -> manifest = String(bytes); "config.json" -> config = String(bytes); "layout.json" -> layout = String(bytes) }
            }
        }
        val m = JSONObject(manifest ?: error("manifest.json tidak ada"))
        require(m.optString("app") == "com.rzz.launcher" && m.optInt("format") == 1) { "Bukan backup RZZ yang valid" }
        val n = prefs.importJson(config ?: error("config.json tidak ada")).getOrThrow()
        layout?.let { l -> onLayout?.invoke(l) }
        n
    }
}
