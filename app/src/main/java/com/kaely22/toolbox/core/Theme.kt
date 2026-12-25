package com.kaely22.toolbox.core

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Graphite = Color(0xFF0C0A12)
private val Surface = Color(0xFF16121E)
private val SurfaceHigh = Color(0xFF1F1A2B)
private val Border = Color(0xFF332B44)
private val Violet = Color(0xFF9D7BFF)
private val VioletDeep = Color(0xFF2E1F52)
private val TextMain = Color(0xFFECE6F5)
private val TextMuted = Color(0xFF9A8FB0)
private val Honey = Color(0xFFF2B36B)
private val Iris = Color(0xFFA8B8FF)
private val Danger = Color(0xFFFF6B7A)

private val ToolboxColors = darkColorScheme(
    primary = Violet,
    onPrimary = Color(0xFF150A30),
    primaryContainer = VioletDeep,
    onPrimaryContainer = Color(0xFFDCCBFF),
    inversePrimary = VioletDeep,
    secondary = Iris,
    onSecondary = Color(0xFF101A3D),
    secondaryContainer = Color(0xFF1E2748),
    onSecondaryContainer = Color(0xFFD3DCFF),
    tertiary = Honey,
    onTertiary = Color(0xFF2B1A00),
    tertiaryContainer = Color(0xFF3B2A10),
    onTertiaryContainer = Color(0xFFFFDDB8),
    background = Graphite,
    onBackground = TextMain,
    surface = Graphite,
    onSurface = TextMain,
    surfaceVariant = SurfaceHigh,
    onSurfaceVariant = TextMuted,
    surfaceTint = Violet,
    inverseSurface = TextMain,
    inverseOnSurface = Graphite,
    error = Danger,
    onError = Color(0xFF2A0A0D),
    errorContainer = Color(0xFF3E1620),
    onErrorContainer = Color(0xFFFFC9CF),
    outline = Border,
    outlineVariant = SurfaceHigh,
    scrim = Color(0xFF000000)
)

@Composable
fun ToolboxTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ToolboxColors, content = content)
}

val CardSurface = Surface
