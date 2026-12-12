package com.sakuku.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Layer 1: Primitive Tokens (Crystal Liquid Glass v3.0.0)
private object PrimitiveColors {
    val Emerald700 = Color(0xFF047857)
    val Emerald500 = Color(0xFF10B981)
    val Emerald400 = Color(0xFF34D399)
    val EmeraldSoftLight = Color(0xFFECFDF5)
    val EmeraldSoftDark = Color(0xFF064E3B)

    val Cobalt700 = Color(0xFF1D4ED8)
    val Cobalt600 = Color(0xFF2563EB)
    val Cobalt500 = Color(0xFF3B82F6)
    val Sky400 = Color(0xFF38BDF8)
    val SkySoftLight = Color(0xFFEFF6FF)
    val SkySoftDark = Color(0xFF172554)

    val LightBgTop = Color(0xFFE6F0FF)
    val LightBgBottom = Color(0xFFF3F7FF)
    val LightSkyTop = Color(0xFFAACFFF)
    val LightSkyMid = Color(0xFFD5E7FF)
    val Slate50 = Color(0xFFF8FAFC)
    val Slate100 = Color(0xFFF1F5F9)
    val Slate200 = Color(0xFFE2E8F0)
    val Slate600 = Color(0xFF475569)
    val Slate900 = Color(0xFF0F172A)
    val White = Color(0xFFFFFFFF)

    val NightBgTop = Color(0xFF040814)
    val NightBgBottom = Color(0xFF091229)
    val NightSkyTop = Color(0xFF132D69)
    val NightSkyMid = Color(0xFF0B1C42)
    val NightSurface = Color(0xFF0D172E)
    val NightSurfaceHi = Color(0xFF162547)
    val NightSurfaceVar = Color(0xFF1B2B4F)
    val NightBorder = Color(0xFF273A63)
    val NightMuted = Color(0xFFA2B5D4)

    val Red700 = Color(0xFFB91C1C)
    val Red400 = Color(0xFFF87171)
    val RedSoftLight = Color(0xFFFEF2F2)
    val RedSoftDark = Color(0xFF3F1319)

    val Amber700 = Color(0xFFB45309)
    val Amber400 = Color(0xFFFBBF24)
    val AmberSoftLight = Color(0xFFFFFBEB)
    val AmberSoftDark = Color(0xFF3D250B)

    val Purple600 = Color(0xFF7C3AED)
    val Purple400 = Color(0xFFA78BFA)
    val PurpleSoftLight = Color(0xFFF5F3FF)
    val PurpleSoftDark = Color(0xFF2A1C4D)

    val Teal600 = Color(0xFF0D9488)
    val Teal400 = Color(0xFF2DD4BF)
    val Rose600 = Color(0xFFE11D48)
    val Rose400 = Color(0xFFFB7185)
}

// Layer 2: Semantic & Crystal Liquid Glass Tokens (True Translucent Optical Glass)
@Immutable
data class SakuKuColors(
    val isDark: Boolean,
    val background: Color,
    val backgroundBottom: Color,
    val skyTop: Color,
    val skyMid: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val border: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val primary: Color,
    val onPrimary: Color,
    val primarySoft: Color,
    val accentBlue: Color,
    val accentBlueSoft: Color,
    val accentPurple: Color,
    val accentPurpleSoft: Color,
    val income: Color,
    val incomeSoft: Color,
    val expense: Color,
    val expenseSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val transfer: Color,
    val glassFillTop: Color,
    val glassFillBottom: Color,
    val glassSheetTop: Color,
    val glassSheetBottom: Color,
    val glassHeroTop: Color,
    val glassHeroBottom: Color,
    val glassRimTop: Color,
    val glassRimBottom: Color,
    val dockFill: Color,
    val dockActivePill: Color,
    val orbPrimary: Color,
    val orbSecondary: Color
)

val LightSakuKuColors = SakuKuColors(
    isDark = false,
    background = PrimitiveColors.LightBgTop,
    backgroundBottom = PrimitiveColors.LightBgBottom,
    skyTop = PrimitiveColors.LightSkyTop,
    skyMid = PrimitiveColors.LightSkyMid,
    surface = PrimitiveColors.White,
    surfaceVariant = PrimitiveColors.White.copy(alpha = 0.56f),
    border = PrimitiveColors.Slate900.copy(alpha = 0.12f),
    textPrimary = PrimitiveColors.Slate900,
    textMuted = PrimitiveColors.Slate600,
    primary = PrimitiveColors.Emerald700,
    onPrimary = PrimitiveColors.White,
    primarySoft = PrimitiveColors.EmeraldSoftLight,
    accentBlue = PrimitiveColors.Cobalt600,
    accentBlueSoft = PrimitiveColors.SkySoftLight,
    accentPurple = PrimitiveColors.Purple600,
    accentPurpleSoft = PrimitiveColors.PurpleSoftLight,
    income = PrimitiveColors.Emerald700,
    incomeSoft = PrimitiveColors.EmeraldSoftLight,
    expense = PrimitiveColors.Red700,
    expenseSoft = PrimitiveColors.RedSoftLight,
    warning = PrimitiveColors.Amber700,
    warningSoft = PrimitiveColors.AmberSoftLight,
    transfer = PrimitiveColors.Cobalt600,
    // Crystal translucent glass — lets living sky/weather refract cleanly through cards!
    glassFillTop = PrimitiveColors.White.copy(alpha = 0.56f),
    glassFillBottom = PrimitiveColors.White.copy(alpha = 0.34f),
    glassSheetTop = PrimitiveColors.White.copy(alpha = 0.78f),
    glassSheetBottom = Color(0xFFEAF3FF).copy(alpha = 0.72f),
    glassHeroTop = PrimitiveColors.Cobalt600.copy(alpha = 0.76f),
    glassHeroBottom = PrimitiveColors.Cobalt700.copy(alpha = 0.62f),
    glassRimTop = PrimitiveColors.White.copy(alpha = 0.96f),
    glassRimBottom = PrimitiveColors.Cobalt600.copy(alpha = 0.18f),
    dockFill = PrimitiveColors.White.copy(alpha = 0.48f),
    dockActivePill = PrimitiveColors.White.copy(alpha = 0.82f),
    orbPrimary = PrimitiveColors.Cobalt500.copy(alpha = 0.28f),
    orbSecondary = PrimitiveColors.Emerald500.copy(alpha = 0.24f)
)

val DarkSakuKuColors = SakuKuColors(
    isDark = true,
    background = PrimitiveColors.NightBgTop,
    backgroundBottom = PrimitiveColors.NightBgBottom,
    skyTop = PrimitiveColors.NightSkyTop,
    skyMid = PrimitiveColors.NightSkyMid,
    surface = PrimitiveColors.NightSurface,
    surfaceVariant = Color.White.copy(alpha = 0.09f),
    border = Color.White.copy(alpha = 0.14f),
    textPrimary = PrimitiveColors.Slate50,
    textMuted = PrimitiveColors.NightMuted,
    primary = PrimitiveColors.Emerald400,
    onPrimary = Color(0xFF042416),
    primarySoft = PrimitiveColors.EmeraldSoftDark.copy(alpha = 0.72f),
    accentBlue = PrimitiveColors.Sky400,
    accentBlueSoft = PrimitiveColors.SkySoftDark.copy(alpha = 0.78f),
    accentPurple = PrimitiveColors.Purple400,
    accentPurpleSoft = PrimitiveColors.PurpleSoftDark.copy(alpha = 0.78f),
    income = PrimitiveColors.Emerald400,
    incomeSoft = PrimitiveColors.EmeraldSoftDark.copy(alpha = 0.72f),
    expense = PrimitiveColors.Red400,
    expenseSoft = PrimitiveColors.RedSoftDark.copy(alpha = 0.72f),
    warning = PrimitiveColors.Amber400,
    warningSoft = PrimitiveColors.AmberSoftDark.copy(alpha = 0.72f),
    transfer = PrimitiveColors.Sky400,
    // True Crystal Liquid Glass (ultra-clear refraction, zero matte/doff feel!)
    glassFillTop = Color(0xFF93C5FD).copy(alpha = 0.14f),
    glassFillBottom = Color(0xFF0F1C3A).copy(alpha = 0.24f),
    glassSheetTop = Color(0xFF15254A).copy(alpha = 0.62f),
    glassSheetBottom = Color(0xFF081024).copy(alpha = 0.74f),
    glassHeroTop = Color(0xFF2B74F0).copy(alpha = 0.56f),
    glassHeroBottom = Color(0xFF1643A3).copy(alpha = 0.44f),
    glassRimTop = PrimitiveColors.White.copy(alpha = 0.44f),
    glassRimBottom = Color(0xFF38BDF8).copy(alpha = 0.16f),
    dockFill = Color(0xFF0E1B38).copy(alpha = 0.36f),
    dockActivePill = Color.White.copy(alpha = 0.14f),
    orbPrimary = PrimitiveColors.Cobalt600.copy(alpha = 0.38f),
    orbSecondary = PrimitiveColors.Emerald500.copy(alpha = 0.28f)
)

val LocalSakuKuColors = staticCompositionLocalOf { DarkSakuKuColors }

// Layer 3: Component, Spacing, Radius & Monetary Typography Tokens
object SakuKuSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
    val minTouch = 48.dp
}

object SakuKuRadius {
    val card = 24.dp
    val bento = 22.dp
    val input = 16.dp
    val chip = 14.dp
    val pill = 34.dp
    val fab = 28.dp
}

object SakuKuNumericStyles {
    val heroAmount = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum"
    )

    val bentoAmount = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.4).sp,
        fontFeatureSettings = "tnum"
    )

    val sectionAmount = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontFeatureSettings = "tnum"
    )

    val rowAmount = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum"
    )

    val captionAmount = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    )
}

fun categoryAccentColor(token: String, isDark: Boolean): Color {
    return when (token.lowercase()) {
        "emerald" -> if (isDark) PrimitiveColors.Emerald400 else PrimitiveColors.Emerald700
        "amber" -> if (isDark) PrimitiveColors.Amber400 else PrimitiveColors.Amber700
        "blue", "navy" -> if (isDark) PrimitiveColors.Sky400 else PrimitiveColors.Cobalt600
        "rose" -> if (isDark) PrimitiveColors.Rose400 else PrimitiveColors.Rose600
        "teal" -> if (isDark) PrimitiveColors.Teal400 else PrimitiveColors.Teal600
        "purple" -> if (isDark) PrimitiveColors.Purple400 else PrimitiveColors.Purple600
        else -> if (isDark) PrimitiveColors.NightMuted else PrimitiveColors.Slate600
    }
}
