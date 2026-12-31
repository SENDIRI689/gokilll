package com.rzz.launcher

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import java.io.File

object Fonts {
    private fun file(c: Context) = File(c.filesDir, "custom_font.ttf")
    fun load(c: Context): Typeface? = file(c).takeIf { it.exists() }?.let { runCatching { Typeface.createFromFile(it) }.getOrNull() }

    fun import(c: Context, uri: Uri): Result<Unit> = runCatching {
        val tmp = File(c.filesDir, "font.tmp")
        c.contentResolver.openInputStream(uri)!!.use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
        val ok = runCatching { Typeface.createFromFile(tmp) }.getOrNull()
        if (ok == null || ok == Typeface.DEFAULT) { tmp.delete(); error("File font tidak valid (butuh TTF/OTF)") }
        tmp.copyTo(file(c), overwrite = true); tmp.delete()
    }

    fun reset(c: Context) { file(c).delete() }
}
