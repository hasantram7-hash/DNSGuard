package com.dnsguard.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.dnsguard.core.ThemeMode

object LiquidGlassPalette {
    val MidnightTop = Color(0xFF070B19)
    val SapphireBottom = Color(0xFF0E1A36)
    val GlassSurface = Color(0xA616223C)       // #16223C @ 65% opacity
    val GlassSurfaceStrong = Color(0xBF16223C) // #16223C @ 75% opacity
    val GlassBorder = Color(0x29FFFFFF)        // rgba(255, 255, 255, 0.16)
    val ElectricCyan = Color(0xFF00D4FF)
    val ElectricCyanSoft = Color(0x3300D4FF)
    val CoralRed = Color(0xFFFF453A)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xB3DCE6FF)

    val BackgroundBrush: Brush = Brush.verticalGradient(
        colors = listOf(MidnightTop, SapphireBottom)
    )
}

private val LiquidGlassScheme = darkColorScheme(
    primary = LiquidGlassPalette.ElectricCyan,
    onPrimary = Color(0xFF04101A),
    secondary = Color(0xFF8AA4D6),
    background = LiquidGlassPalette.MidnightTop,
    onBackground = LiquidGlassPalette.TextPrimary,
    surface = LiquidGlassPalette.GlassSurface,
    onSurface = LiquidGlassPalette.TextPrimary,
    surfaceVariant = Color(0x801B2A4A),
    onSurfaceVariant = LiquidGlassPalette.TextSecondary,
    outline = LiquidGlassPalette.GlassBorder,
    outlineVariant = LiquidGlassPalette.GlassBorder,
    error = LiquidGlassPalette.CoralRed
)

@Composable
fun DnsGuardTheme(
    @Suppress("UNUSED_PARAMETER") themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LiquidGlassScheme,
        content = content
    )
}
