package com.example.keyconfig.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Studio design tokens. */
object KC {
    val Obsidian = Color(0xFF070A10)
    val ObsidianHi = Color(0xFF0C111B)
    val PanelSolid = Color(0xFF111827)
    val Panel = PanelSolid.copy(alpha = 0.85f)
    val PanelRaised = Color(0xFF172033)
    val Hairline = Color.White.copy(alpha = 0.08f)
    val HairlineStrong = Color.White.copy(alpha = 0.14f)
    val Plate = Color(0xFF090D16)

    val Cyan = Color(0xFF5CE1FF)
    val CyanDeep = Color(0xFF1FA9D6)
    val Magenta = Color(0xFFFF4FA3)
    val Amber = Color(0xFFFFB547)
    val Danger = Color(0xFFFF5A6A)

    val TextHi = Color(0xFFE9EDF3)
    val TextMid = Color(0xFF9AA4B4)
    val TextLo = Color(0xFF5E6878)

    val Mono = FontFamily.Monospace
}

private val StudioColors = darkColorScheme(
    primary = KC.Cyan,
    onPrimary = Color(0xFF001F29),
    primaryContainer = Color(0xFF0E3A47),
    onPrimaryContainer = Color(0xFFB8F0FF),
    secondary = KC.Magenta,
    onSecondary = Color(0xFF3B0018),
    secondaryContainer = Color(0xFF123C48),
    onSecondaryContainer = Color(0xFFB8F0FF),
    tertiary = KC.Amber,
    background = KC.Obsidian,
    onBackground = KC.TextHi,
    surface = KC.PanelSolid,
    onSurface = KC.TextHi,
    surfaceVariant = Color(0xFF1B2434),
    onSurfaceVariant = KC.TextMid,
    surfaceContainerLowest = KC.Obsidian,
    surfaceContainerLow = Color(0xFF0D121C),
    surfaceContainer = KC.PanelSolid,
    surfaceContainerHigh = KC.PanelRaised,
    surfaceContainerHighest = Color(0xFF1D2740),
    outline = Color(0xFF2E3747),
    outlineVariant = Color(0xFF1E2633),
    error = KC.Danger,
    scrim = Color.Black
)

private val StudioType = Typography(
    displaySmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 34.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 26.sp, letterSpacing = (-0.3).sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, letterSpacing = 0.3.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp),
    labelSmall = TextStyle(fontFamily = KC.Mono, fontWeight = FontWeight.Medium, fontSize = 10.sp, letterSpacing = 1.2.sp)
)

@Composable
fun KeyCraftTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = StudioColors, typography = StudioType, content = content)
}
