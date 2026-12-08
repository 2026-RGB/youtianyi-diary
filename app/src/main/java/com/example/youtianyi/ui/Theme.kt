package com.example.youtianyi.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Paper = Color(0xFFF7F3EC)
private val Ink = Color(0xFF2D2A26)
private val Accent = Color(0xFFB4653A)
private val AccentSoft = Color(0xFFF2E2D6)

private val LightColors = lightColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    primaryContainer = AccentSoft,
    onPrimaryContainer = Ink,
    background = Paper,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFEFEAE1),
    onSurfaceVariant = Color(0xFF6F6961),
    outline = Color(0xFFD8D0C4)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFE39A71),
    onPrimary = Color(0xFF241A14),
    primaryContainer = Color(0xFF4A3224),
    onPrimaryContainer = Color(0xFFFFE7D7),
    background = Color(0xFF171614),
    onBackground = Color(0xFFF3EEE6),
    surface = Color(0xFF23211E),
    onSurface = Color(0xFFF3EEE6),
    surfaceVariant = Color(0xFF302C27),
    onSurfaceVariant = Color(0xFFC3B9AC),
    outline = Color(0xFF4A443D)
)

@Composable
fun YouTianYiTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) DarkColors else LightColors
    MaterialTheme(colorScheme = colors, content = content)
}
