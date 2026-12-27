package com.example.digicam.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFFFD24D),
    onPrimary = Color(0xFF1A1712),
    secondary = Color(0xFFFFD24D),
    background = Color(0xFF14100C),
    surface = Color(0xFF211C16),
    onBackground = Color(0xFFF5EDD8),
    onSurface = Color(0xFFF5EDD8)
)

@Composable
fun DigicamTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkScheme, content = content)
}
