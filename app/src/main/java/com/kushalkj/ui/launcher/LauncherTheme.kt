package com.kushalkj.ui.launcher

import android.graphics.Color

data class LauncherTheme(
    val id: String,
    val label: String,
    val backgroundTop: Int,
    val backgroundBottom: Int,
    val surface: Int,
    val surfaceStroke: Int,
    val accent: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val chipInactiveBg: Int,
    val cornerRadiusDp: Float,
    val dockRadiusDp: Float,
    val monospaceClock: Boolean = false,
)

object LauncherThemes {
    val ONE_UI = LauncherTheme(
        id = "oneui",
        label = "One UI",
        backgroundTop = Color.parseColor("#0B0E14"),
        backgroundBottom = Color.parseColor("#131A26"),
        surface = Color.parseColor("#1D2533"),
        surfaceStroke = Color.parseColor("#2E3A4F"),
        accent = Color.parseColor("#3E82F7"),
        textPrimary = Color.parseColor("#F5F7FA"),
        textSecondary = Color.parseColor("#9BA6B8"),
        chipInactiveBg = Color.parseColor("#1A2230"),
        cornerRadiusDp = 24f,
        dockRadiusDp = 28f,
    )

    val PIXEL = LauncherTheme(
        id = "pixel",
        label = "Pixel",
        backgroundTop = Color.parseColor("#101418"),
        backgroundBottom = Color.parseColor("#192129"),
        surface = Color.parseColor("#242E38"),
        surfaceStroke = Color.parseColor("#354352"),
        accent = Color.parseColor("#8AB4F8"),
        textPrimary = Color.parseColor("#F1F5F9"),
        textSecondary = Color.parseColor("#A5B4C4"),
        chipInactiveBg = Color.parseColor("#1C252E"),
        cornerRadiusDp = 28f,
        dockRadiusDp = 32f,
    )

    val NOTHING = LauncherTheme(
        id = "nothing",
        label = "Nothing",
        backgroundTop = Color.parseColor("#000000"),
        backgroundBottom = Color.parseColor("#0A0A0A"),
        surface = Color.parseColor("#141414"),
        surfaceStroke = Color.parseColor("#333333"),
        accent = Color.parseColor("#D71921"),
        textPrimary = Color.parseColor("#FFFFFF"),
        textSecondary = Color.parseColor("#9A9A9A"),
        chipInactiveBg = Color.parseColor("#141414"),
        cornerRadiusDp = 16f,
        dockRadiusDp = 20f,
        monospaceClock = true,
    )

    val COLOR_OS = LauncherTheme(
        id = "coloros",
        label = "ColorOS",
        backgroundTop = Color.parseColor("#08161C"),
        backgroundBottom = Color.parseColor("#0E2A33"),
        surface = Color.parseColor("#143642"),
        surfaceStroke = Color.parseColor("#245768"),
        accent = Color.parseColor("#17C3B2"),
        textPrimary = Color.parseColor("#F0FDFA"),
        textSecondary = Color.parseColor("#99D5CF"),
        chipInactiveBg = Color.parseColor("#122E38"),
        cornerRadiusDp = 22f,
        dockRadiusDp = 26f,
    )

    val HYPER_OS = LauncherTheme(
        id = "hyperos",
        label = "HyperOS",
        backgroundTop = Color.parseColor("#12101D"),
        backgroundBottom = Color.parseColor("#211A38"),
        surface = Color.parseColor("#2A2245"),
        surfaceStroke = Color.parseColor("#44386D"),
        accent = Color.parseColor("#7C6CF6"),
        textPrimary = Color.parseColor("#F7F5FF"),
        textSecondary = Color.parseColor("#B5AED1"),
        chipInactiveBg = Color.parseColor("#211B38"),
        cornerRadiusDp = 20f,
        dockRadiusDp = 26f,
    )

    val ALL: List<LauncherTheme> = listOf(ONE_UI, PIXEL, NOTHING, COLOR_OS, HYPER_OS)

    fun byId(id: String?): LauncherTheme = ALL.firstOrNull { it.id == id } ?: ONE_UI
}
