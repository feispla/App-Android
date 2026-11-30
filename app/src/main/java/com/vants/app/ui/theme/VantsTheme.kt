package com.vants.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object VantsColors {
    val Background = Color(0xFF09090B)
    val Surface = Color(0xFF111114)
    val SurfaceElevated = Color(0xFF18181B)
    val SurfaceBorder = Color(0xFF27272A)
    val Crimson = Color(0xFFDC2626)
    val CrimsonBright = Color(0xFFEF4444)
    val CrimsonMuted = Color(0xFF450A0A)
    val Emerald = Color(0xFF10B981)
    val EmeraldContainer = Color(0xFF064E3B)
    val Amber = Color(0xFFF59E0B)
    val AmberContainer = Color(0xFF451A03)
    val TextPrimary = Color(0xFFFAFAFA)
    val TextSecondary = Color(0xFFA1A1AA)
}

private val VantsDarkColorScheme = darkColorScheme(
    primary = VantsColors.Crimson,
    onPrimary = Color.White,
    primaryContainer = VantsColors.CrimsonMuted,
    onPrimaryContainer = Color(0xFFFECACA),
    secondary = VantsColors.Emerald,
    onSecondary = Color(0xFF022C22),
    secondaryContainer = VantsColors.EmeraldContainer,
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = VantsColors.Amber,
    onTertiary = Color(0xFF1C1917),
    tertiaryContainer = VantsColors.AmberContainer,
    onTertiaryContainer = Color(0xFFFDE68A),
    background = VantsColors.Background,
    onBackground = VantsColors.TextPrimary,
    surface = VantsColors.Surface,
    onSurface = VantsColors.TextPrimary,
    surfaceVariant = VantsColors.SurfaceElevated,
    onSurfaceVariant = VantsColors.TextSecondary,
    outline = VantsColors.SurfaceBorder,
    outlineVariant = Color(0xFF1F1F23),
    error = VantsColors.CrimsonBright,
    onError = Color.White,
)

private val VantsTypography = Typography(
    headlineSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
    ),
)

@Composable
fun VantsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VantsDarkColorScheme,
        typography = VantsTypography,
        content = content,
    )
}
