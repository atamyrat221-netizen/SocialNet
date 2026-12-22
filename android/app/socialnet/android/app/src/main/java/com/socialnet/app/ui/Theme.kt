package com.socialnet.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF2D6CDF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8E5FF),
    onPrimaryContainer = Color(0xFF0B2A66),
    secondary = Color(0xFF00A889),
    onSecondary = Color.White,
    surface = Color(0xFFF7F9FC),
    onSurface = Color(0xFF172033),
    surfaceVariant = Color(0xFFE8EDF6),
    error = Color(0xFFC62828)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8AB4FF),
    onPrimary = Color(0xFF082349),
    primaryContainer = Color(0xFF1B3A75),
    onPrimaryContainer = Color(0xFFD8E5FF),
    secondary = Color(0xFF4DD0B1),
    onSecondary = Color(0xFF00382F),
    surface = Color(0xFF10151F),
    onSurface = Color(0xFFE6EAF2),
    surfaceVariant = Color(0xFF1E2635),
    error = Color(0xFFFF6B6B)
)

@Composable
fun SocialTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) DarkColors else LightColors
    MaterialTheme(colorScheme = colors, content = content)
}
