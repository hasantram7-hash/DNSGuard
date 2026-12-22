package com.dnsguard.app

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.dnsguard.core.ThemeMode

object LiquidGlassPalette {
    val MidnightTop = Color(0xFF070B19)
    val SapphireBottom = Color(0xFF0E1A36)
    val GlassSurface = Color(0xA616223C)       // #16223C @ 65% opacity
    val GlassSurfaceStrong = Color(0xCC131E36) // #131E36 @ 80% opacity
    val GlassBorder = Color(0x2EFFFFFF)        // rgba(255, 255, 255, 0.18)
    val ElectricCyan = Color(0xFF00D4FF)
    val ElectricCyanSoft = Color(0x3300D4FF)
    val CoralRed = Color(0xFFFF453A)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xB8DCE6FF)

    val BackgroundBrush: Brush = Brush.verticalGradient(
        colors = listOf(MidnightTop, Color(0xFF0A1228), SapphireBottom)
    )
}

private val LiquidGlassScheme = darkColorScheme(
    primary = LiquidGlassPalette.ElectricCyan,
    onPrimary = Color(0xFF04101A),
    secondary = Color(0xFF8AA4D6),
    onSecondary = Color(0xFF071022),
    background = LiquidGlassPalette.MidnightTop,
    onBackground = LiquidGlassPalette.TextPrimary,
    surface = LiquidGlassPalette.GlassSurface,
    onSurface = LiquidGlassPalette.TextPrimary,
    surfaceVariant = Color(0x991B2A4A),
    onSurfaceVariant = LiquidGlassPalette.TextSecondary,
    outline = LiquidGlassPalette.GlassBorder,
    outlineVariant = Color(0x1FFFFFFF),
    error = LiquidGlassPalette.CoralRed,
    onError = Color.White
)

private fun cleanText(size: Int, weight: FontWeight, lineHeight: Int, letterSpacing: Float = 0f) = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontStyle = FontStyle.Normal,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.sp,
    color = LiquidGlassPalette.TextPrimary
)

private val LiquidGlassTypography = Typography(
    displayLarge = cleanText(40, FontWeight.Bold, 46, -0.5f),
    headlineLarge = cleanText(30, FontWeight.Bold, 36, -0.4f),
    headlineMedium = cleanText(24, FontWeight.Bold, 30, -0.2f),
    titleLarge = cleanText(21, FontWeight.Bold, 26, -0.1f),
    titleMedium = cleanText(16, FontWeight.SemiBold, 22, 0f),
    titleSmall = cleanText(14, FontWeight.SemiBold, 20, 0.1f),
    bodyLarge = cleanText(15, FontWeight.Normal, 22, 0.1f),
    bodyMedium = cleanText(14, FontWeight.Normal, 20, 0.15f),
    bodySmall = cleanText(12, FontWeight.Normal, 16, 0.2f),
    labelLarge = cleanText(14, FontWeight.SemiBold, 18, 0.1f),
    labelMedium = cleanText(11, FontWeight.SemiBold, 14, 0.6f),
    labelSmall = cleanText(10, FontWeight.Medium, 12, 0.5f)
)

@Composable
fun DnsGuardTheme(
    @Suppress("UNUSED_PARAMETER") themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LiquidGlassScheme,
        typography = LiquidGlassTypography
    ) {
        CompositionLocalProvider(LocalContentColor provides LiquidGlassPalette.TextPrimary) {
            content()
        }
    }
}
