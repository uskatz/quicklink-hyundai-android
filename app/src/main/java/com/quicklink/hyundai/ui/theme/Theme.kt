package com.quicklink.hyundai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Clean, airy daylight palette
val CanvasLight = Color(0xFFF4F7FB)
val SurfaceWhite = Color(0xFFFFFFFF)
val SurfaceSubtle = Color(0xFFEEF3F9)
val BorderLight = Color(0xFFE2E8F0)

val BrandBlue = Color(0xFF0066FF)
val BrandBlueSoft = Color(0xFFEBF3FF)

val HotAccent = Color(0xFFEA580C)
val HotSoft = Color(0xFFFFF1E6)
val HotBorder = Color(0xFFFED7AA)

val ColdAccent = Color(0xFF0284C7)
val ColdSoft = Color(0xFFE6F4FF)
val ColdBorder = Color(0xFFBAE6FD)

val Emerald = Color(0xFF059669)
val EmeraldSoft = Color(0xFFE6F9F1)

val Crimson = Color(0xFFDC2626)
val CrimsonSoft = Color(0xFFFEECEC)

val GoldAccent = Color(0xFFD97706)
val GoldSoft = Color(0xFFFEF6E4)

val VioletAccent = Color(0xFF7C3AED)

val TextPrimary = Color(0xFF0F172A)
val TextSecondary = Color(0xFF64748B)

private val QuickLinkLightScheme = lightColorScheme(
    primary = BrandBlue,
    onPrimary = Color.White,
    primaryContainer = BrandBlueSoft,
    onPrimaryContainer = Color(0xFF003B99),
    secondary = Emerald,
    onSecondary = Color.White,
    secondaryContainer = EmeraldSoft,
    onSecondaryContainer = Color(0xFF065F46),
    tertiary = HotAccent,
    onTertiary = Color.White,
    tertiaryContainer = HotSoft,
    onTertiaryContainer = Color(0xFF9A3412),
    background = CanvasLight,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceSubtle,
    onSurfaceVariant = TextSecondary,
    outline = BorderLight,
    error = Crimson,
    onError = Color.White
)

@Composable
fun QuickLinkTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = QuickLinkLightScheme,
        content = content
    )
}

fun parseHexColor(hex: String, fallback: Color = BrandBlue): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(fallback)
}
