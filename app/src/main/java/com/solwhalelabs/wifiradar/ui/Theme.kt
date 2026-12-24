package com.solwhalelabs.wifiradar.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object RadarColors {
    val Canvas = Color(0xFF000000)
    val SurfaceLow = Color(0xFF0A0A0A)
    val SurfaceCard = Color(0xFF111111)
    val SurfaceElevated = Color(0xFF141416)
    val Hairline = Color(0xFF1F1F1F)
    val HairlineStrong = Color(0xFF2E2E32)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFD0D0D6)
    val TextMuted = Color(0xFF8E8E96)
    val ButtonPrimaryBg = Color(0xFFFFFFFF)
    val ButtonPrimaryFg = Color(0xFF000000)
    val BadgeCriticalBg = Color(0xFF261212)
    val BadgeCriticalFg = Color(0xFFF4A8A8)
    val BadgeHighBg = Color(0xFF241A12)
    val BadgeHighFg = Color(0xFFF0C79C)
    val BadgeMediumBg = Color(0xFF1D1D20)
    val BadgeMediumFg = Color(0xFFD8D8E0)
    val BadgeClearBg = Color(0xFF121814)
    val BadgeClearFg = Color(0xFFA8D8B8)
}

private val MonochromeColorScheme = darkColorScheme(
    primary = RadarColors.ButtonPrimaryBg,
    onPrimary = RadarColors.ButtonPrimaryFg,
    background = RadarColors.Canvas,
    onBackground = RadarColors.TextPrimary,
    surface = RadarColors.SurfaceLow,
    onSurface = RadarColors.TextPrimary,
    surfaceVariant = RadarColors.SurfaceElevated,
    onSurfaceVariant = RadarColors.TextMuted,
    outline = RadarColors.Hairline,
)

@Composable
fun RadarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MonochromeColorScheme,
        content = content,
    )
}
