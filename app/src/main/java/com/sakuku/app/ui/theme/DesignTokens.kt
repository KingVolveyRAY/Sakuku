package com.sakuku.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Layer 1: Primitive Tokens (aligned with DESIGN.md and WCAG AA >= 4.5:1)
private object PrimitiveColors {
    val Emerald700 = Color(0xFF047857)
    val Emerald400 = Color(0xFF34D399)
    val EmeraldSoftLight = Color(0xFFECFDF5)
    val EmeraldSoftDark = Color(0xFF064E3B)

    val Slate50 = Color(0xFFF8FAFC)
    val Slate100 = Color(0xFFF1F5F9)
    val Slate200 = Color(0xFFE2E8F0)
    val Slate600 = Color(0xFF475569)
    val Slate900 = Color(0xFF0F172A)
    val White = Color(0xFFFFFFFF)

    val NightBg = Color(0xFF0B1120)
    val NightSurface = Color(0xFF151E2E)
    val NightSurfaceVar = Color(0xFF1E293B)
    val NightBorder = Color(0xFF243247)
    val NightMuted = Color(0xFF94A3B8)

    val Red700 = Color(0xFFB91C1C)
    val Red400 = Color(0xFFF87171)
    val RedSoftLight = Color(0xFFFEF2F2)
    val RedSoftDark = Color(0xFF450A0A)

    val Amber700 = Color(0xFFB45309)
    val Amber400 = Color(0xFFFBBF24)
    val AmberSoftLight = Color(0xFFFFFBEB)
    val AmberSoftDark = Color(0xFF451A03)

    val Blue600 = Color(0xFF2563EB)
    val Blue400 = Color(0xFF60A5FA)
    val Teal600 = Color(0xFF0D9488)
    val Teal400 = Color(0xFF2DD4BF)
    val Rose600 = Color(0xFFE11D48)
    val Rose400 = Color(0xFFFB7185)
}

// Layer 2: Semantic Tokens
@Immutable
data class SakuKuColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val border: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val primary: Color,
    val onPrimary: Color,
    val primarySoft: Color,
    val income: Color,
    val incomeSoft: Color,
    val expense: Color,
    val expenseSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val transfer: Color
)

val LightSakuKuColors = SakuKuColors(
    isDark = false,
    background = PrimitiveColors.Slate50,
    surface = PrimitiveColors.White,
    surfaceVariant = PrimitiveColors.Slate100,
    border = PrimitiveColors.Slate200,
    textPrimary = PrimitiveColors.Slate900,
    textMuted = PrimitiveColors.Slate600,
    primary = PrimitiveColors.Emerald700,
    onPrimary = PrimitiveColors.White,
    primarySoft = PrimitiveColors.EmeraldSoftLight,
    income = PrimitiveColors.Emerald700,
    incomeSoft = PrimitiveColors.EmeraldSoftLight,
    expense = PrimitiveColors.Red700,
    expenseSoft = PrimitiveColors.RedSoftLight,
    warning = PrimitiveColors.Amber700,
    warningSoft = PrimitiveColors.AmberSoftLight,
    transfer = PrimitiveColors.Blue600
)

val DarkSakuKuColors = SakuKuColors(
    isDark = true,
    background = PrimitiveColors.NightBg,
    surface = PrimitiveColors.NightSurface,
    surfaceVariant = PrimitiveColors.NightSurfaceVar,
    border = PrimitiveColors.NightBorder,
    textPrimary = PrimitiveColors.Slate50,
    textMuted = PrimitiveColors.NightMuted,
    primary = PrimitiveColors.Emerald400,
    onPrimary = Color(0xFF052E16),
    primarySoft = PrimitiveColors.EmeraldSoftDark,
    income = PrimitiveColors.Emerald400,
    incomeSoft = PrimitiveColors.EmeraldSoftDark,
    expense = PrimitiveColors.Red400,
    expenseSoft = PrimitiveColors.RedSoftDark,
    warning = PrimitiveColors.Amber400,
    warningSoft = PrimitiveColors.AmberSoftDark,
    transfer = PrimitiveColors.Blue400
)

val LocalSakuKuColors = staticCompositionLocalOf { LightSakuKuColors }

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
    val card = 16.dp
    val input = 12.dp
    val chip = 10.dp
    val fab = 16.dp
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
        "blue", "navy" -> if (isDark) PrimitiveColors.Blue400 else PrimitiveColors.Blue600
        "rose" -> if (isDark) PrimitiveColors.Rose400 else PrimitiveColors.Rose600
        "teal" -> if (isDark) PrimitiveColors.Teal400 else PrimitiveColors.Teal600
        else -> if (isDark) PrimitiveColors.NightMuted else PrimitiveColors.Slate600
    }
}
