package com.kaely22.toolbox.core

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Graphite = Color(0xFF0C1114)
private val Surface = Color(0xFF131E24)
private val SurfaceHigh = Color(0xFF1A262D)
private val Border = Color(0xFF24343D)
private val Emerald = Color(0xFF2EE6A6)
private val EmeraldDeep = Color(0xFF173A31)
private val TextMain = Color(0xFFE6EEF2)
private val TextMuted = Color(0xFF7D939E)
private val Amber = Color(0xFFF2C14E)
private val Sky = Color(0xFF6DD3FF)
private val Danger = Color(0xFFFF6B6B)

private val ToolboxColors = darkColorScheme(
    primary = Emerald,
    onPrimary = Color(0xFF06231A),
    primaryContainer = EmeraldDeep,
    onPrimaryContainer = Color(0xFFA8F5D8),
    inversePrimary = EmeraldDeep,
    secondary = Sky,
    onSecondary = Color(0xFF04202B),
    secondaryContainer = Color(0xFF123240),
    onSecondaryContainer = Color(0xFFBEE8FF),
    tertiary = Amber,
    onTertiary = Color(0xFF2B2000),
    tertiaryContainer = Color(0xFF3B2E0B),
    onTertiaryContainer = Color(0xFFFFE2A3),
    background = Graphite,
    onBackground = TextMain,
    surface = Graphite,
    onSurface = TextMain,
    surfaceVariant = SurfaceHigh,
    onSurfaceVariant = TextMuted,
    surfaceTint = Emerald,
    inverseSurface = TextMain,
    inverseOnSurface = Graphite,
    error = Danger,
    onError = Color(0xFF2A0A0A),
    errorContainer = Color(0xFF3A1518),
    onErrorContainer = Color(0xFFFFC9C9),
    outline = Border,
    outlineVariant = SurfaceHigh,
    scrim = Color(0xFF000000)
)

@Composable
fun ToolboxTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ToolboxColors, content = content)
}

val CardSurface = Surface
