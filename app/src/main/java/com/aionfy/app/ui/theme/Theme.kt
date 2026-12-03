package com.aionfy.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object AionfyColors {
    val AmoledBlack = Color(0xFF000000)
    val ObsidianCard = Color(0xFF111113)
    val ObsidianElevated = Color(0xFF18181B)
    val ObsidianBorder = Color(0xFF222226)
    val ObsidianBorderActive = Color(0xFF3F3F46)

    val SilverPrimary = Color(0xFFF5F5F7)
    val SilverSecondary = Color(0xFF8E8E93)
    val SilverMuted = Color(0xFF48484A)
    val GlassSurface = Color(0x14FFFFFF)
    val GlassSurfaceElevated = Color(0x21FFFFFF)
    val GlassBorderStrong = Color(0x47FFFFFF)
    val GlassBorderSoft = Color(0x14FFFFFF)

    val PriorityHigh = Color(0xFFFF453A)
    val PriorityMedium = Color(0xFFFF9F0A)
    val PriorityLow = Color(0xFF64D2FF)
    val SuccessGreen = Color(0xFF30D158)
}

private val AionfyDarkScheme = darkColorScheme(
    primary = AionfyColors.SilverPrimary,
    onPrimary = AionfyColors.AmoledBlack,
    secondary = AionfyColors.SilverSecondary,
    onSecondary = AionfyColors.AmoledBlack,
    background = AionfyColors.AmoledBlack,
    onBackground = AionfyColors.SilverPrimary,
    surface = Color(0xFF0A0A0C),
    onSurface = AionfyColors.SilverPrimary,
    surfaceVariant = Color(0xFF141416),
    onSurfaceVariant = AionfyColors.SilverSecondary,
    outline = AionfyColors.GlassBorderSoft,
    error = AionfyColors.PriorityHigh
)

val AionfyTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Light,
        fontSize = 54.sp,
        lineHeight = 60.sp,
        letterSpacing = (-1.5).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 19.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    )
)

@Composable
fun AionfyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AionfyDarkScheme,
        typography = AionfyTypography,
        content = content
    )
}
