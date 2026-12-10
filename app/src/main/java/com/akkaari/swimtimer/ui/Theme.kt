package com.akkaari.swimtimer.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.akkaari.swimtimer.data.Stroke
import com.akkaari.swimtimer.data.Swimmer

object Palette {
    val Bg = Color(0xFF0A0F1C)
    val Card = Color(0xFF121A2C)
    val CardHigh = Color(0xFF1A2439)
    val Line = Color(0xFF263250)
    val Text = Color(0xFFE6EDF7)
    val Muted = Color(0xFF8B9AB4)
    val Aqua = Color(0xFF38BDF8)
    val Amber = Color(0xFFFBBF24)
    val Green = Color(0xFF34D399)
    val Red = Color(0xFFF87171)
}

val Swimmer.color: Color
    get() = when (this) {
        Swimmer.ARYAN -> Palette.Aqua
        Swimmer.AKSHAT -> Palette.Amber
    }

val Stroke.color: Color
    get() = when (this) {
        Stroke.FREESTYLE -> Color(0xFF38BDF8)
        Stroke.BACKSTROKE -> Color(0xFFA78BFA)
        Stroke.BREASTSTROKE -> Color(0xFF34D399)
        Stroke.BUTTERFLY -> Color(0xFFF472B6)
    }

private val scheme = darkColorScheme(
    primary = Palette.Aqua,
    onPrimary = Color(0xFF002338),
    primaryContainer = Color(0xFF0E3A55),
    onPrimaryContainer = Color(0xFFCDEBFF),
    secondary = Palette.Amber,
    onSecondary = Color(0xFF2B1D00),
    background = Palette.Bg,
    onBackground = Palette.Text,
    surface = Palette.Bg,
    onSurface = Palette.Text,
    surfaceVariant = Palette.CardHigh,
    onSurfaceVariant = Palette.Muted,
    surfaceContainerLowest = Palette.Bg,
    surfaceContainerLow = Palette.Card,
    surfaceContainer = Palette.Card,
    surfaceContainerHigh = Palette.CardHigh,
    surfaceContainerHighest = Color(0xFF222D45),
    outline = Palette.Line,
    outlineVariant = Palette.Line,
    error = Palette.Red,
)

val Mono = FontFamily.Monospace

private val type = Typography().let { t ->
    t.copy(
        headlineSmall = t.headlineSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
        titleLarge = t.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = t.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelSmall = t.labelSmall.copy(letterSpacing = 0.8.sp),
    )
}

val TimeStyle = TextStyle(fontFamily = Mono, fontWeight = FontWeight.SemiBold, fontSize = 20.sp)

@Composable
fun SwimTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = type, content = content)
}
