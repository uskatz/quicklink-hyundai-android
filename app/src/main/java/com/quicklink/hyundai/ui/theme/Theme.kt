package com.quicklink.hyundai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val NavyCanvas = Color(0xFF08111F)
val NavySurface = Color(0xFF111D30)
val NavySurfaceElevated = Color(0xFF1A2A44)
val NavyOutline = Color(0xFF283C5C)

val IceBlue = Color(0xFF38BDF8)
val ElectricBlue = Color(0xFF3B82F6)
val Emerald = Color(0xFF10B981)
val AmberWarm = Color(0xFFF97316)
val Crimson = Color(0xFFEF4444)
val GoldAccent = Color(0xFFEAB308)
val VioletAccent = Color(0xFF8B5CF6)

val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF94A3B8)

private val QuickLinkDarkScheme = darkColorScheme(
    primary = IceBlue,
    onPrimary = Color(0xFF041C2C),
    primaryContainer = Color(0xFF0C3554),
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = Emerald,
    onSecondary = Color(0xFF022C22),
    tertiary = AmberWarm,
    onTertiary = Color(0xFF2B1103),
    background = NavyCanvas,
    onBackground = TextPrimary,
    surface = NavySurface,
    onSurface = TextPrimary,
    surfaceVariant = NavySurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = NavyOutline,
    error = Crimson,
    onError = Color.White
)

@Composable
fun QuickLinkTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = QuickLinkDarkScheme,
        content = content
    )
}

fun parseHexColor(hex: String, fallback: Color = IceBlue): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(fallback)
}
