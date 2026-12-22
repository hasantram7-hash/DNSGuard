package com.dnsguard.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.dnsguard.core.ThemeMode

private val LightColors = lightColorScheme(
    primary = Color(0xFF10B981),          // Crisp Emerald (no blue neon glow)
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF065F46),
    secondary = Color(0xFF0E0F12),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFF3F4F6),       // Porcelain light canvas
    onBackground = Color(0xFF0E0F12),
    surface = Color(0xFFFFFFFF),          // Satin white cards
    onSurface = Color(0xFF0E0F12),
    surfaceVariant = Color(0xFFECEEF2),
    onSurfaceVariant = Color(0xFF626670),
    outline = Color(0x140F1013),
    outlineVariant = Color(0x120F1013),
    error = Color(0xFFE11D48),
    onError = Color(0xFFFFFFFF)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF34D399),          // Emerald pulse
    onPrimary = Color(0xFF052E16),
    primaryContainer = Color(0x2634D399),
    onPrimaryContainer = Color(0xFF6EE7B7),
    secondary = Color(0xFFF4F4F5),
    onSecondary = Color(0xFF09090B),
    background = Color(0xFF09090B),       // Matte Obsidian OLED (no blue tint)
    onBackground = Color(0xFFF4F4F5),
    surface = Color(0xFF121215),          // Graphite cards
    onSurface = Color(0xFFF4F4F5),
    surfaceVariant = Color(0xFF1C1C21),
    onSurfaceVariant = Color(0xFF9A9EA8),
    outline = Color(0x17FFFFFF),
    outlineVariant = Color(0x14FFFFFF),
    error = Color(0xFFFB7185),
    onError = Color(0xFF4C0519)
)

private fun sansStyle(size: Int, weight: FontWeight, lineHeight: Int, letterSpacing: Float = 0f) = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontStyle = FontStyle.Normal,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.sp
)

private val DnsGuardTypography = Typography(
    displayLarge = sansStyle(38, FontWeight.Bold, 44, -0.5f),
    headlineLarge = sansStyle(28, FontWeight.Bold, 34, -0.4f),
    headlineMedium = sansStyle(22, FontWeight.Bold, 28, -0.2f),
    titleLarge = sansStyle(20, FontWeight.Bold, 26, -0.1f),
    titleMedium = sansStyle(16, FontWeight.SemiBold, 22, 0f),
    titleSmall = sansStyle(14, FontWeight.SemiBold, 20, 0.1f),
    bodyLarge = sansStyle(15, FontWeight.Normal, 22, 0.1f),
    bodyMedium = sansStyle(14, FontWeight.Normal, 20, 0.15f),
    bodySmall = sansStyle(12, FontWeight.Normal, 16, 0.2f),
    labelLarge = sansStyle(14, FontWeight.SemiBold, 18, 0.1f),
    labelMedium = sansStyle(11, FontWeight.SemiBold, 14, 0.6f),
    labelSmall = sansStyle(10, FontWeight.Medium, 12, 0.5f)
)

@Composable
fun DnsGuardTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val scheme = if (useDark) DarkColors else LightColors

    MaterialTheme(
        colorScheme = scheme,
        typography = DnsGuardTypography
    ) {
        CompositionLocalProvider(LocalContentColor provides scheme.onBackground) {
            content()
        }
    }
}
