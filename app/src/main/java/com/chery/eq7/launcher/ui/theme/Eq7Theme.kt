package com.chery.eq7.launcher.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.chery.eq7.launcher.R

val Eq7ArabicFontFamily = FontFamily(
    Font(R.font.eq7_arabic_light, FontWeight.Light),
    Font(R.font.eq7_arabic_regular, FontWeight.Normal),
    Font(R.font.eq7_arabic_medium, FontWeight.Medium),
    Font(R.font.eq7_arabic_semibold, FontWeight.SemiBold),
    Font(R.font.eq7_arabic_bold, FontWeight.Bold)
)

val Eq7Typography = Typography(
    displayLarge = TextStyle(fontFamily = Eq7ArabicFontFamily, fontWeight = FontWeight.Light, fontSize = 57.sp),
    displayMedium = TextStyle(fontFamily = Eq7ArabicFontFamily, fontWeight = FontWeight.Normal, fontSize = 45.sp),
    headlineLarge = TextStyle(fontFamily = Eq7ArabicFontFamily, fontWeight = FontWeight.Bold, fontSize = 32.sp),
    headlineMedium = TextStyle(fontFamily = Eq7ArabicFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 24.sp),
    titleLarge = TextStyle(fontFamily = Eq7ArabicFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp),
    titleMedium = TextStyle(fontFamily = Eq7ArabicFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    titleSmall = TextStyle(fontFamily = Eq7ArabicFontFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp),
    bodyLarge = TextStyle(fontFamily = Eq7ArabicFontFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp),
    bodyMedium = TextStyle(fontFamily = Eq7ArabicFontFamily, fontWeight = FontWeight.Normal, fontSize = 13.sp),
    bodySmall = TextStyle(fontFamily = Eq7ArabicFontFamily, fontWeight = FontWeight.Normal, fontSize = 11.sp),
    labelLarge = TextStyle(fontFamily = Eq7ArabicFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
    labelMedium = TextStyle(fontFamily = Eq7ArabicFontFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp),
    labelSmall = TextStyle(fontFamily = Eq7ArabicFontFamily, fontWeight = FontWeight.Medium, fontSize = 10.sp)
)

enum class CockpitLayout(val id: String) {
    SPATIAL_GLASS("spatial_glass"),
    DIAGONAL_SPLIT("diagonal_split"),
    CINEMATIC_HORIZON("cinematic_horizon"),
    CLASSIC("classic")
}

data class CockpitPalette(
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val accent: Color,
    val accentSoft: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val cardSurface: Color,
    val cardBorder: Color,
    val isLight: Boolean
) {
    val backgroundBrush: Brush
        get() = Brush.linearGradient(listOf(bgTop, bgMid, bgBottom))
}

object Eq7Colors {
    val BoardBg = Color(0xFF0C151C)
    val DropdownStart = Color(0xF0212D38)
    val DropdownEnd = Color(0xF01D2732)
    val DropdownBorder = Color(0x3DFFFFFF)
    val DropdownScrim = Color(0x8A000000)

    val CyanAccent = Color(0xFF22D3EE)
    val BlueAccent = Color(0xFF3B82F6)
    val AmberAccent = Color(0xFFF59E0B)
    val EmeraldGreen = Color(0xFF10B981)
    val DangerRed = Color(0xFFEF4444)

    val SpatialGlass = CockpitPalette(
        bgTop = Color(0xFF162330),
        bgMid = Color(0xFF1E303E),
        bgBottom = Color(0xFF344A5A),
        accent = CyanAccent,
        accentSoft = Color(0x3322D3EE),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFB6C7D6),
        cardSurface = Color(0x9E192734),
        cardBorder = Color(0x38FFFFFF),
        isLight = false
    )

    val DiagonalSplit = CockpitPalette(
        bgTop = Color(0xFFADBCC8),
        bgMid = Color(0xFFDDE7EF),
        bgBottom = Color(0xFFEDF2F7),
        accent = BlueAccent,
        accentSoft = Color(0x2B3B82F6),
        textPrimary = Color(0xFF0F172A),
        textSecondary = Color(0xFF475569),
        cardSurface = Color(0xD9F8FAFC),
        cardBorder = Color(0x5A94A3B8),
        isLight = true
    )

    val CinematicHorizon = CockpitPalette(
        bgTop = Color(0xFF272D35),
        bgMid = Color(0xFF444C55),
        bgBottom = Color(0xFF847E77),
        accent = AmberAccent,
        accentSoft = Color(0x33F59E0B),
        textPrimary = Color(0xFFFFFBEB),
        textSecondary = Color(0xFFE7E5E4),
        cardSurface = Color(0x9E242930),
        cardBorder = Color(0x40F59E0B),
        isLight = false
    )

    val Classic = CockpitPalette(
        bgTop = Color(0xFF0D161F),
        bgMid = Color(0xFF15212C),
        bgBottom = Color(0xFF2F414F),
        accent = CyanAccent,
        accentSoft = Color(0x3322D3EE),
        textPrimary = Color(0xFFF1F5F9),
        textSecondary = Color(0xFF94A3B8),
        cardSurface = Color(0xAD101B24),
        cardBorder = Color(0x3822D3EE),
        isLight = false
    )

    fun paletteFor(layout: CockpitLayout): CockpitPalette = when (layout) {
        CockpitLayout.SPATIAL_GLASS -> SpatialGlass
        CockpitLayout.DIAGONAL_SPLIT -> DiagonalSplit
        CockpitLayout.CINEMATIC_HORIZON -> CinematicHorizon
        CockpitLayout.CLASSIC -> Classic
    }

    val DropdownBrush = Brush.verticalGradient(listOf(DropdownStart, DropdownEnd))
}
