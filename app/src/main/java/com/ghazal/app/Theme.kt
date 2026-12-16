package com.ghazal.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object Gz {
    val Sand = Color(0xFFF7F4EE)
    val Sand2 = Color(0xFFEFEAE0)
    val Ink = Color(0xFF14201D)
    val Ink2 = Color(0xFF3A4A45)
    val Muted = Color(0xFF6A7C77)
    val Teal = Color(0xFF0E6B5C)
    val TealDark = Color(0xFF0A4B41)
    val TealLight = Color(0xFFE6F1EE)
    val Gold = Color(0xFFC0913B)
    val GoldLight = Color(0xFFFBF1DC)
    val Card = Color(0xFFFFFFFF)
    val Line = Color(0xFFE7E2D6)
    val Red = Color(0xFFB4372E)
    val RedLight = Color(0xFFFBEAE8)
    val Green = Color(0xFF1E7A4E)
    val GreenLight = Color(0xFFE7F5EC)
}

val Cairo = FontFamily(
    Font(R.font.cairo_regular, FontWeight.Normal),
    Font(R.font.cairo_bold, FontWeight.Bold)
)

private val scheme = lightColorScheme(
    primary = Gz.Teal,
    onPrimary = Color.White,
    secondary = Gz.Gold,
    onSecondary = Color.White,
    background = Gz.Sand,
    onBackground = Gz.Ink,
    surface = Gz.Card,
    onSurface = Gz.Ink,
    error = Gz.Red,
    onError = Color.White
)

@Composable
fun GhazalTheme(content: @Composable () -> Unit) {
    val base = Typography()
    MaterialTheme(
        colorScheme = scheme,
        typography = Typography(
            bodyLarge = base.bodyLarge.copy(fontFamily = Cairo, fontSize = 16.sp),
            bodyMedium = base.bodyMedium.copy(fontFamily = Cairo, fontSize = 14.sp),
            bodySmall = base.bodySmall.copy(fontFamily = Cairo, fontSize = 12.sp),
            titleLarge = base.titleLarge.copy(fontFamily = Cairo, fontWeight = FontWeight.Bold),
            titleMedium = base.titleMedium.copy(fontFamily = Cairo, fontWeight = FontWeight.Bold),
            labelLarge = base.labelLarge.copy(fontFamily = Cairo, fontWeight = FontWeight.Bold)
        ),
        content = content
    )
}
