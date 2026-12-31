package com.rzz.launcher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color

/** Real pixel processing (box blur on a downscaled copy + dim). No depth effect: Android gives launchers no depth map. */
object WallpaperFx {
    fun process(src: Bitmap, blur: Int, dim: Int): Bitmap {
        var out = src
        if (blur > 0) {
            val scale = 240f / maxOf(src.width, src.height)
            val w = maxOf(1, (src.width * scale).toInt()); val h = maxOf(1, (src.height * scale).toInt())
            val small = Bitmap.createScaledBitmap(src, w, h, true).copy(Bitmap.Config.ARGB_8888, true)
            val px = IntArray(w * h)
            small.getPixels(px, 0, w, 0, 0, w, h)
            val tmp = IntArray(px.size)
            val r = 1 + blur / 12
            pass(px, tmp, w, h, r, true); pass(tmp, px, w, h, r, false)
            small.setPixels(px, 0, w, 0, 0, w, h)
            out = Bitmap.createScaledBitmap(small, src.width, src.height, true)
        }
        if (dim > 0) {
            out = out.copy(Bitmap.Config.ARGB_8888, true)
            Canvas(out).drawColor(Color.argb((dim.coerceIn(0, 90) * 255) / 100, 0, 0, 0))
        }
        return out
    }

    private fun pass(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int, horiz: Boolean) {
        val n = if (horiz) w else h
        val lines = if (horiz) h else w
        for (l in 0 until lines) for (i in 0 until n) {
            var a = 0; var rr = 0; var g = 0; var b = 0; var c = 0
            for (k in -r..r) {
                val j = (i + k).coerceIn(0, n - 1)
                val p = if (horiz) src[l * w + j] else src[j * w + l]
                a += p ushr 24; rr += (p shr 16) and 255; g += (p shr 8) and 255; b += p and 255; c++
            }
            val o = ((a / c) shl 24) or ((rr / c) shl 16) or ((g / c) shl 8) or (b / c)
            if (horiz) dst[l * w + i] = o else dst[i * w + l] = o
        }
    }
}
