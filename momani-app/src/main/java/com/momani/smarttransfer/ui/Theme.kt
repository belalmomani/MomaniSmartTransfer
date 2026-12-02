package com.momani.smarttransfer.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF00696B), onPrimary = Color.White,
    secondary = Color(0xFF0B9AA0), background = Color(0xFFF6FBFA), surface = Color(0xFFF6FBFA),
)
private val Dark = darkColorScheme(
    primary = Color(0xFF4FD8DA), onPrimary = Color(0xFF003738),
    secondary = Color(0xFF27B8BD), background = Color(0xFF0D1514), surface = Color(0xFF0D1514),
)

@Composable
fun MomaniTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
