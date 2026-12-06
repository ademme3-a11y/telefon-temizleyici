package com.ademme.temizleyici

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Palette {
    val good = Color(0xFF2BD18B)
    val warn = Color(0xFFFFB020)
    val bad = Color(0xFFFF5470)

    /** Önemli (korunan) dosyalar */
    val important = Color(0xFFFF3B3B)
}

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8B7CFF),
    onPrimary = Color(0xFF14103A),
    primaryContainer = Color(0xFF2A2563),
    onPrimaryContainer = Color(0xFFE4E0FF),
    secondary = Color(0xFF3DDBC7),
    onSecondary = Color(0xFF00201C),
    background = Color(0xFF0B0E14),
    onBackground = Color(0xFFE8EAF0),
    surface = Color(0xFF0B0E14),
    onSurface = Color(0xFFE8EAF0),
    surfaceVariant = Color(0xFF171C26),
    onSurfaceVariant = Color(0xFF9AA3B5),
    outline = Color(0xFF2B3240),
    outlineVariant = Color(0xFF222836),
    error = Palette.bad,
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF5B4BFF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE7E4FF),
    onPrimaryContainer = Color(0xFF17104F),
    secondary = Color(0xFF00A896),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFF4F5FA),
    onBackground = Color(0xFF12151C),
    surface = Color(0xFFF4F5FA),
    onSurface = Color(0xFF12151C),
    surfaceVariant = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0xFF5F6878),
    outline = Color(0xFFD9DDE8),
    outlineVariant = Color(0xFFE6E9F2),
    error = Palette.bad,
)

private val Sans = FontFamily.SansSerif

private val AppTypography = Typography(
    displaySmall = TextStyle(fontFamily = Sans, fontSize = 38.sp, lineHeight = 42.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp),
    headlineMedium = TextStyle(fontFamily = Sans, fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.8).sp),
    headlineSmall = TextStyle(fontFamily = Sans, fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    titleLarge = TextStyle(fontFamily = Sans, fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp),
    titleMedium = TextStyle(fontFamily = Sans, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontFamily = Sans, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontFamily = Sans, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = Sans, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = Sans, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = Sans, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontFamily = Sans, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp),
    labelSmall = TextStyle(fontFamily = Sans, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.3.sp),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
