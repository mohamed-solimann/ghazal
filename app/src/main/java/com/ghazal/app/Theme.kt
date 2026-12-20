package com.ghazal.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The look, as tokens. The structure and the flows never change here, only colour, shape and
 * type scale, so the same screens can be shown in more than one direction.
 */
object Gz {
    var Sand = Color(0xFFF7F4EE)
    var Sand2 = Color(0xFFEFEAE0)
    var Ink = Color(0xFF14201D)
    var Ink2 = Color(0xFF3A4A45)
    var Muted = Color(0xFF6A7C77)
    var Teal = Color(0xFF0E6B5C)
    var TealDark = Color(0xFF0A4B41)
    var TealLight = Color(0xFFE6F1EE)
    var Gold = Color(0xFFC0913B)
    var GoldLight = Color(0xFFFBF1DC)
    var Card = Color(0xFFFFFFFF)
    var Line = Color(0xFFE7E2D6)
    var Red = Color(0xFFB4372E)
    var RedLight = Color(0xFFFBEAE8)
    var Green = Color(0xFF1E7A4E)
    var GreenLight = Color(0xFFE7F5EC)

    /** top of the home hero gradient; the middle and the end are Teal and TealDark */
    var HeroTop = Color(0xFF15806F)

    var Radius: Dp = 20.dp
    var BtnRadius: Dp = 14.dp
    var FontScale: Float = 1f
    var ThemeName: String = "default"
}

/** Two directions, both applied to the same screens. */
fun applyTheme(name: String) {
    when (name) {
        "warm" -> {
            Gz.Sand = Color(0xFFFBF6EC)
            Gz.Sand2 = Color(0xFFF1E7D6)
            Gz.Card = Color(0xFFFFFDF9)
            Gz.Line = Color(0xFFEFE3CE)
            Gz.Ink = Color(0xFF1D2B27)
            Gz.Ink2 = Color(0xFF3D4E48)
            Gz.Muted = Color(0xFF77867E)
            Gz.Teal = Color(0xFF2E6F5E)
            Gz.TealDark = Color(0xFF235145)
            Gz.TealLight = Color(0xFFEDF3EE)
            Gz.Gold = Color(0xFFB8892F)
            Gz.GoldLight = Color(0xFFFBF0D8)
            Gz.HeroTop = Color(0xFF3E8B76)
            Gz.Radius = 26.dp
            Gz.BtnRadius = 20.dp
            Gz.FontScale = 1.12f
            Gz.ThemeName = "warm"
        }
        "play" -> {
            Gz.Sand = Color(0xFFF2FBF7)
            Gz.Sand2 = Color(0xFFE1F3EA)
            Gz.Card = Color(0xFFFFFFFF)
            Gz.Line = Color(0xFFD8EEE3)
            Gz.Ink = Color(0xFF11261F)
            Gz.Ink2 = Color(0xFF2F4A40)
            Gz.Muted = Color(0xFF5F7D71)
            Gz.Teal = Color(0xFF12A87B)
            Gz.TealDark = Color(0xFF0A6B4F)
            Gz.TealLight = Color(0xFFE0F7EC)
            Gz.Gold = Color(0xFFF2A007)
            Gz.GoldLight = Color(0xFFFFF1CF)
            Gz.HeroTop = Color(0xFF23D08C)
            Gz.Radius = 28.dp
            Gz.BtnRadius = 24.dp
            Gz.FontScale = 1.0f
            Gz.ThemeName = "play"
        }
        else -> {
            Gz.ThemeName = "default"
        }
    }
}

val Cairo = FontFamily(
    Font(R.font.cairo_regular, FontWeight.Normal),
    Font(R.font.cairo_bold, FontWeight.Bold)
)

@Composable
fun GhazalTheme(content: @Composable () -> Unit) {
    val base = Typography()
    val scheme = lightColorScheme(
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
    val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides androidx.compose.ui.unit.Density(d.density, Gz.FontScale)) {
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
}
