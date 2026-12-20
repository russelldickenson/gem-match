package com.gemmatch.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.gemmatch.R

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

// Display: Grandstander ExtraBold — bouncy hand-cut caps used only for the outlined
// cartoon art (CartoonText, PlayButton labels, big numerals). Never set flat body copy in it.
private val GemDisplay = FontFamily(Font(R.font.grandstander_extrabold, FontWeight.ExtraBold))

// UI: Baloo 2 — chunky rounded text face with a tall x-height, readable at 14–17sp on navy.
// Bundled static weights (OFL) in res/font.
private val GemFont = FontFamily(
    Font(R.font.baloo2_medium, FontWeight.Medium),
    Font(R.font.baloo2_semibold, FontWeight.SemiBold),
    Font(R.font.baloo2_bold, FontWeight.Bold),
)

// Role scale. Every slot carries the face and its own line height, so nothing falls back
// to the platform font and no call site needs to invent a size or a fake weight.
// Display slots: Grandstander ExtraBold, outlined art only. All other slots: Baloo 2 flat.
val GemTypography = Typography(
    displayLarge = TextStyle(fontFamily = GemDisplay, fontWeight = FontWeight.ExtraBold, fontSize = 60.sp, lineHeight = 62.sp, color = GemColors.Text), // hero title
    displayMedium = TextStyle(fontFamily = GemDisplay, fontWeight = FontWeight.ExtraBold, fontSize = 52.sp, lineHeight = 54.sp, color = GemColors.Text), // moves counter
    displaySmall = TextStyle(fontFamily = GemDisplay, fontWeight = FontWeight.ExtraBold, fontSize = 36.sp, lineHeight = 40.sp, color = GemColors.Text), // dialog titles
    headlineLarge = TextStyle(fontFamily = GemDisplay, fontWeight = FontWeight.ExtraBold, fontSize = 32.sp, lineHeight = 36.sp, color = GemColors.Text), // screen titles, current level node
    headlineMedium = TextStyle(fontFamily = GemDisplay, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, lineHeight = 28.sp, color = GemColors.Text), // CTA labels, level nodes
    headlineSmall = TextStyle(fontFamily = GemDisplay, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, lineHeight = 22.sp, color = GemColors.Text), // zone banner name
    titleLarge = TextStyle(fontFamily = GemFont, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp, color = GemColors.Text), // screen context, feedback message
    titleMedium = TextStyle(fontFamily = GemFont, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp, color = GemColors.Text), // full-size UI labels
    titleSmall = TextStyle(fontFamily = GemFont, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 22.sp, color = GemColors.Text), // scores, counters, short emphasis
    bodyLarge = TextStyle(fontFamily = GemFont, fontWeight = FontWeight.Medium, fontSize = 17.sp, lineHeight = 24.sp, color = GemColors.Text), // tips, dialog lines
    bodyMedium = TextStyle(fontFamily = GemFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp, color = GemColors.TextDim), // meta lines
    bodySmall = TextStyle(fontFamily = GemFont, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 18.sp, color = GemColors.TextDim), // errors, long captions
    labelLarge = TextStyle(fontFamily = GemFont, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp, color = GemColors.Text), // GemButton
    labelMedium = TextStyle(fontFamily = GemFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp, color = GemColors.Text), // compact GemButton
    labelSmall = TextStyle(fontFamily = GemFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp, color = GemColors.TextDim), // captions (Sound, MOVES, booster names)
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
    ) {
        // Plain Text(...) calls inherit Baloo 2 from here; every explicit style must come
        // from GemTypography (or copy one) so its font family is never left unset.
        CompositionLocalProvider(LocalTextStyle provides TextStyle(fontFamily = GemFont)) {
            content()
        }
    }
}
