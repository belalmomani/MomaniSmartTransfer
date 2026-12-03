package com.momani.smarttransfer.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Colors taken from the app icon: deep teal to bright cyan, with the blue of the phone and TV screens. */
object Brand {
    val Deep = Color(0xFF00535B)
    val Teal = Color(0xFF00696B)
    val Mid = Color(0xFF00A6B2)
    val Cyan = Color(0xFF19D5E6)
    val Blue = Color(0xFF2F6BFF)
    val Ok = Color(0xFF2E9E6B)
    val Bad = Color(0xFFD64545)
    val Warn = Color(0xFFB77800)

    val Header = Brush.linearGradient(listOf(Deep, Mid, Cyan))
    val Hero = Brush.linearGradient(listOf(Teal, Mid))
}

private val Light = lightColorScheme(
    primary = Brand.Teal, onPrimary = Color.White,
    primaryContainer = Color(0xFFCDF5F5), onPrimaryContainer = Color(0xFF00363A),
    secondary = Color(0xFF0B7F86), onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDF1F1), onSecondaryContainer = Color(0xFF0A3B3E),
    tertiary = Brand.Blue, onTertiary = Color.White,
    background = Color(0xFFF3F9F8), onBackground = Color(0xFF111D1C),
    surface = Color.White, onSurface = Color(0xFF111D1C),
    surfaceVariant = Color(0xFFE2F0EF), onSurfaceVariant = Color(0xFF3E5251),
    surfaceContainer = Color(0xFFEAF4F3), surfaceContainerHigh = Color(0xFFE2F0EF),
    outline = Color(0xFF7C9694), outlineVariant = Color(0xFFCADFDD),
    error = Brand.Bad,
)

private val Dark = darkColorScheme(
    primary = Color(0xFF4FD8DA), onPrimary = Color(0xFF003739),
    primaryContainer = Color(0xFF004F52), onPrimaryContainer = Color(0xFFBDF4F5),
    secondary = Color(0xFF7FD3D7), onSecondary = Color(0xFF00363A),
    secondaryContainer = Color(0xFF1B4448), onSecondaryContainer = Color(0xFFCDEEF0),
    tertiary = Color(0xFF9DB8FF), onTertiary = Color(0xFF002A78),
    background = Color(0xFF0B1514), onBackground = Color(0xFFE0ECEB),
    surface = Color(0xFF122120), onSurface = Color(0xFFE0ECEB),
    surfaceVariant = Color(0xFF1F3534), onSurfaceVariant = Color(0xFFB4CBC9),
    surfaceContainer = Color(0xFF172928), surfaceContainerHigh = Color(0xFF1F3534),
    outline = Color(0xFF7C9694), outlineVariant = Color(0xFF2C4443),
    error = Color(0xFFFF8A8A),
)

private val Shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

private val Type = Typography().run {
    copy(
        headlineSmall = headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 17.sp),
        bodyMedium = bodyMedium.copy(fontSize = 15.sp, lineHeight = 22.sp),
        bodySmall = bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
        labelLarge = labelLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
    )
}

@Composable
fun MomaniTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Dark else Light,
        shapes = Shapes,
        typography = Type,
        content = content,
    )
}
