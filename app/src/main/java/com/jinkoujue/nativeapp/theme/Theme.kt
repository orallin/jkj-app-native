package com.jinkoujue.nativeapp.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val RedPrimary = Color(0xFFC0392B)
val RedSoft = Color(0xFFFBE9E7)
val Ink = Color(0xFF222222)
val LineColor = Color(0xFFE0E0E0)

private val LightColors = lightColorScheme(
    primary = RedPrimary,
    onPrimary = Color.White,
    background = Color(0xFFF5F5F7),
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    outline = LineColor
)
private val DarkColors = darkColorScheme(
    primary = RedPrimary,
    onPrimary = Color.White
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content
    )
}
