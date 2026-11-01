package com.gemmatch.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object GemColors {
    val Backdrop = Color(0xFF1B4A8A)
    val BackdropLight = Color(0xFF3B7FCB)
    val BackdropTop = Color(0xFF5A46C9)
    val BackdropMid = Color(0xFF332F9A)
    val BackdropBottom = Color(0xFF141A55)
    val BackdropGlow = Color(0xFFB79BFF)
    val Panel = Color(0xFF1B2F5E)
    val PlateOutline = Color(0xFF4A78C2)
    val BtnTop = Color(0xFF5BE6C8)
    val BtnBottom = Color(0xFF2DB596)
    val BtnAltTop = Color(0xFF6B9BE3)
    val BtnAltBottom = Color(0xFF3A66B2)
    val LockedText = Color(0xFFC9D4EA)
    val LockedTop = Color(0xFF5B7399)
    val LockedBottom = Color(0xFF45597D)
    val OffWhiteTop = Color(0xFFFFFDF6)
    val OffWhiteBottom = Color(0xFFEBE1CB)
    val TrackOff = Color(0x47FFFFFF)
    val ToggleOn = Color(0xFF35C2A4)
    val SoftTeal = Color(0xFF3DD6B5)
    val SoftTealBorder = Color(0xFF28A58B)
    val FrameTop = Color(0xFFFFCA4A)
    val FrameBottom = Color(0xFFFF8A1F)
    val FrameOutline = Color(0xFF0D1B3E)
    val FrameShadow = Color(0xFF123764)
    val Cell = Color(0xFF3A3A68)
    val CellAlt = Color(0xFF2A2B56)
    val CellBorder = Color(0xFF1B1C3E)
    val Text = Color(0xFFEAF0FB)
    val TextDim = Color(0xFF9FB0CE)
    val Accent = Color(0xFF3DD6B5)
    val OnAccent = Color(0xFF10222B)
    val Danger = Color(0xFFF2667A)
    val Star = Color(0xFFFFD34D)
    val StarOff = Color(0xFF4A5675)
    val Locked = Color(0xFF2A3348)
}

private val Sans = FontFamily.SansSerif

val GemTypography = Typography(
    displayLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.ExtraBold, fontSize = 48.sp, color = GemColors.Text),
    headlineLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 32.sp, color = GemColors.Text),
    headlineMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 26.sp, color = GemColors.Text),
    titleLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = GemColors.Text),
    bodyLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 18.sp, color = GemColors.Text),
    labelLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 20.sp),
)

@Composable
fun GemMatchTheme(content: @Composable () -> Unit) {
    @Suppress("UNUSED_VARIABLE") val dark = isSystemInDarkTheme() // the game has one calm dark look
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = GemColors.Accent, onPrimary = GemColors.OnAccent,
            background = GemColors.Backdrop, onBackground = GemColors.Text,
            surface = GemColors.Panel, onSurface = GemColors.Text,
        ),
        typography = GemTypography,
        content = content,
    )
}
