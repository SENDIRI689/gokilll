package com.rzz.launcher

import android.graphics.Color

enum class OsStyle(val label: String, val corner: Int, bg: String, text: String, accent: String) {
    IOS("iOS 27 inspired", 24, "#000000", "#FFFFFF", "#0A84FF"),
    ONEUI("One UI 9 inspired", 30, "#101114", "#F2F2F2", "#3E91FF"),
    ORIGIN("OriginOS 7 inspired", 16, "#0E1116", "#EEF3FF", "#4C8DFF"),
    COLOR("ColorOS 17 inspired", 20, "#0F1412", "#EFF7F1", "#2DD36F"),
    REDMAGIC("REDMAGIC OS 12 inspired", 6, "#0A0A0A", "#FFFFFF", "#FF2D3D"),
    RZZ("RZZ Original (Dark Purple)", 20, "#0B0712", "#F5F0FC", "#9B5CFF");

    val bgColor = Color.parseColor(bg)
    val textColor = Color.parseColor(text)
    val accentColor = Color.parseColor(accent)

    companion object {
        val components = listOf("home", "drawer", "control", "notification", "widgets", "gaming", "lockscreen")
        fun of(name: String) = values().firstOrNull { it.name == name } ?: RZZ
    }
}
