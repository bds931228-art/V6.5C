package com.chery.eq7.launcher.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class DisplayProfile {
    ULTRAWIDE_12_3_720,   // 1920x720 (8:3 aspect ratio, 12.3" automotive ultrawide)
    FULL_HD_12_3_1080,    // 1920x1080 (16:9 aspect ratio, 12.3" landscape)
    COMPACT_LANDSCAPE     // Smaller head units / high-DPI fallback
}

@Immutable
data class CockpitMetrics(
    val profile: DisplayProfile = DisplayProfile.FULL_HD_12_3_1080,
    val isUltraWide720: Boolean = false,
    val driverFontScale: Float = 1.14f,
    val topBarHeight: Dp = 60.dp,
    val bottomDockHeight: Dp = 80.dp,
    val dockIconBoxSize: Dp = 48.dp,
    val dockIconGlyphSize: Dp = 25.dp,
    val dockHomeSize: Dp = 54.dp,
    val tempStepperSize: Dp = 42.dp,
    val quickTileHeight: Dp = 78.dp,
    val minTouchTarget: Dp = 48.dp,
    val clockFontSize: TextUnit = 66.sp,
    val diagonalClockFontSize: TextUnit = 74.sp,
    val horizonClockFontSize: TextUnit = 60.sp,
    val spatialMapWeight: Float = 0.41f,
    val spatialCarWeight: Float = 0.59f,
    val classicGaugeWeight: Float = 0.28f,
    val classicCenterWeight: Float = 0.44f,
    val dropdownTopPadding: Dp = 64.dp,
    val dropdownBottomPadding: Dp = 86.dp,
    val dropdownMaxHeight: Dp = 520.dp,
    val dropdownWidthFraction: Float = 0.88f,
    val tpmsBoxHeight: Dp = 240.dp,
    val horizontalGutter: Dp = 20.dp
)

fun computeCockpitMetrics(maxWidth: Dp, maxHeight: Dp): CockpitMetrics {
    val safeHeight = maxHeight.value.coerceAtLeast(320f)
    val aspectRatio = maxWidth.value / safeHeight

    val profile = when {
        aspectRatio >= 2.15f -> DisplayProfile.ULTRAWIDE_12_3_720
        maxHeight < 520.dp -> DisplayProfile.COMPACT_LANDSCAPE
        else -> DisplayProfile.FULL_HD_12_3_1080
    }

    val isUltraWide = profile == DisplayProfile.ULTRAWIDE_12_3_720
    val isShortHeight = maxHeight < 560.dp

    // Boost font scale for comfortable driver-seat legibility on 12.3" displays
    // while keeping compact/short screens safely within vertical bounds
    val driverFontScale = when {
        maxWidth >= 1400.dp && !isShortHeight -> 1.22f   // 1920x1080 @ 160dpi
        maxWidth >= 1400.dp && isShortHeight -> 1.15f    // 1920x720 @ 160dpi
        isUltraWide && isShortHeight -> 1.10f            // 1920x720 @ 240dpi (1280x480dp)
        profile == DisplayProfile.FULL_HD_12_3_1080 -> 1.16f // 1920x1080 @ 240dpi (1280x720dp)
        else -> 1.08f
    }

    val topBar = if (isShortHeight) 54.dp else 62.dp
    val bottomDock = if (isShortHeight) 74.dp else 82.dp
    val availableDropdownH = (maxHeight - topBar - bottomDock - 22.dp).coerceAtLeast(260.dp)

    return CockpitMetrics(
        profile = profile,
        isUltraWide720 = isUltraWide,
        driverFontScale = driverFontScale,
        topBarHeight = topBar,
        bottomDockHeight = bottomDock,
        dockIconBoxSize = if (isShortHeight) 46.dp else 50.dp,
        dockIconGlyphSize = if (isShortHeight) 24.dp else 26.dp,
        dockHomeSize = if (isShortHeight) 50.dp else 56.dp,
        tempStepperSize = if (isShortHeight) 40.dp else 44.dp,
        quickTileHeight = if (isShortHeight) 70.dp else 80.dp,
        minTouchTarget = 48.dp,
        clockFontSize = if (isShortHeight) 54.sp else 66.sp,
        diagonalClockFontSize = if (isShortHeight) 60.sp else 74.sp,
        horizonClockFontSize = if (isShortHeight) 48.sp else 60.sp,
        spatialMapWeight = if (isUltraWide) 0.37f else 0.41f,
        spatialCarWeight = if (isUltraWide) 0.63f else 0.59f,
        classicGaugeWeight = if (isUltraWide) 0.25f else 0.28f,
        classicCenterWeight = if (isUltraWide) 0.50f else 0.44f,
        dropdownTopPadding = topBar + 6.dp,
        dropdownBottomPadding = bottomDock + 8.dp,
        dropdownMaxHeight = availableDropdownH,
        dropdownWidthFraction = if (isUltraWide) 0.92f else 0.88f,
        tpmsBoxHeight = if (isShortHeight) 205.dp else 245.dp,
        horizontalGutter = if (isUltraWide) 22.dp else 18.dp
    )
}

val LocalCockpitMetrics = staticCompositionLocalOf { CockpitMetrics() }
