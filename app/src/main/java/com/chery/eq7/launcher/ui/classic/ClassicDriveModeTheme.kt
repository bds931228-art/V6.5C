package com.chery.eq7.launcher.ui.classic

import android.graphics.Color

data class ClassicPalette(
    val bg: Int,
    val panelBg: Int,
    val cardBg: Int,
    val cardBorder: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val modeAccent: Int,
    val alertRed: Int,
    val regenGreen: Int,
    val amber: Int
)

object ClassicDriveModeTheme {
    val ALERT_RED: Int = Color.parseColor("#FF2A42")
    val REGEN_GREEN: Int = Color.parseColor("#00E676")
    val AMBER: Int = Color.parseColor("#FFB300")

    fun accentFor(mode: ClassicDriveMode): Int = when (mode) {
        ClassicDriveMode.ECO -> Color.parseColor("#00E676")
        ClassicDriveMode.NORMAL -> Color.parseColor("#00D4FF")
        ClassicDriveMode.SPORT -> Color.parseColor("#FF4522")
        ClassicDriveMode.ONE_PEDAL -> Color.parseColor("#B36BFF")
    }

    fun palette(theme: ClassicAppTheme, mode: ClassicDriveMode): ClassicPalette {
        val accent = accentFor(mode)
        return if (theme == ClassicAppTheme.NIGHT) {
            ClassicPalette(
                bg = Color.parseColor("#081018"),
                panelBg = Color.parseColor("#0B131B"),
                cardBg = Color.parseColor("#0C141C"),
                cardBorder = Color.parseColor("#1D3044"),
                textPrimary = Color.parseColor("#F5F8FC"),
                textSecondary = Color.parseColor("#8CA0B8"),
                modeAccent = accent,
                alertRed = ALERT_RED,
                regenGreen = REGEN_GREEN,
                amber = AMBER
            )
        } else {
            ClassicPalette(
                bg = Color.parseColor("#E6ECF4"),
                panelBg = Color.parseColor("#F2F6FA"),
                cardBg = Color.parseColor("#FFFFFF"),
                cardBorder = Color.parseColor("#C8D4E3"),
                textPrimary = Color.parseColor("#0D1724"),
                textSecondary = Color.parseColor("#4F6278"),
                modeAccent = darkenIfNeeded(mode),
                alertRed = Color.parseColor("#D9162F"),
                regenGreen = Color.parseColor("#00994E"),
                amber = Color.parseColor("#C98300")
            )
        }
    }

    private fun darkenIfNeeded(mode: ClassicDriveMode): Int = when (mode) {
        ClassicDriveMode.ECO -> Color.parseColor("#009E50")
        ClassicDriveMode.NORMAL -> Color.parseColor("#0089B8")
        ClassicDriveMode.SPORT -> Color.parseColor("#D93018")
        ClassicDriveMode.ONE_PEDAL -> Color.parseColor("#7B35CC")
    }

    fun chargeColor(percent: Float?): Int = when {
        percent == null -> Color.parseColor("#546880")
        percent < 20f -> ALERT_RED
        percent < 40f -> AMBER
        else -> REGEN_GREEN
    }
}
