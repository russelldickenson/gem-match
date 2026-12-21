package com.gemmatch.ui

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import com.gemmatch.game.model.GemType
import com.gemmatch.game.model.Special
import com.gemmatch.game.ui.CELL_PADDING
import com.gemmatch.game.ui.DialogCard
import com.gemmatch.game.ui.HeroGems
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gemmatch.data.Progress
import com.gemmatch.game.model.Level
import com.gemmatch.ui.theme.GemColors

@Composable
fun BackdropBox(
    reduceMotion: Boolean, glowY: Float, tint: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Transparent,
    content: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        AnimatedBackdrop(reduceMotion, glowY)
        Box(Modifier.fillMaxSize().background(tint))
        Box(Modifier.fillMaxSize().systemBarsPadding()) { content() }
    }
}

@Composable
fun MainMenu(
    progress: Progress,
    errors: List<String>,
    hasLevels: Boolean,
    levels: List<com.gemmatch.game.model.Level>,
    onPlay: () -> Unit,
    onLevelSelect: () -> Unit,
    onSound: (Boolean) -> Unit,
    onReduceMotion: (Boolean) -> Unit,
) {
    var showHelp by remember { mutableStateOf(false) }
    if (showHelp) com.gemmatch.game.ui.HowToPlayDialog(progress.reduceMotion) { showHelp = false }
    BackdropBox(reduceMotion = true, glowY = 0.3f, tint = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.45f)) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    SettingButton("Sound", SettingIcon.Sound, progress.soundOn, onSound)
                    Text("Sound", style = MaterialTheme.typography.labelSmall, maxLines = 2, textAlign = TextAlign.Center)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    SettingButton("Less motion", SettingIcon.Motion, progress.reduceMotion, onReduceMotion)
                    Text("Less motion", style = MaterialTheme.typography.labelSmall, maxLines = 2, textAlign = TextAlign.Center)
                }
            }
            // the title card and actions sit as one centred stack; it scrolls instead of clipping on short screens
            val wide = LocalConfiguration.current.screenWidthDp >= 600
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Column(Modifier.widthIn(max = if (wide) 440.dp else 320.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    // bigger hero and a stacked two-line title so the name outranks every dialog title
                    DialogCard(
                        hero = { HeroGems(listOf(GemType.RUBY, GemType.SAPPHIRE, GemType.EMERALD), progress.reduceMotion, Modifier.size(280.dp, 128.dp)) },
                        heroHeight = 128.dp,
                    ) {
                        // the title is art, not body text: cap font scaling so "Match" can't outgrow the card
                        val d = LocalDensity.current
                        CompositionLocalProvider(LocalDensity provides Density(d.density, fontScale = minOf(d.fontScale, 1.15f))) {
                            CartoonText("Gem\nMatch", 60.sp)
                        }
                    }
                    Spacer(Modifier.height(32.dp))
                    if (hasLevels && levels.isNotEmpty()) {
                        val earned = levels.sumOf { progress.starsFor(it.id) }
                        Column(Modifier.widthIn(max = 256.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            PlayButton(onPlay, label = "PLAY")
                            Spacer(Modifier.height(16.dp))
                            GemButton("Select level", onLevelSelect, CartoonGlyph.Grid, Modifier.fillMaxWidth(), primary = false, prominent = true, chevron = true)
                            Spacer(Modifier.height(12.dp))
                            GemButton("How to play", { showHelp = true }, CartoonGlyph.Help, Modifier.fillMaxWidth(), primary = false, prominent = true, chevron = true)
                        }
                        if (earned > 0) {
                            Spacer(Modifier.height(16.dp))
                            val painter = LocalGemPainter.current
                            Row(
                                Modifier.flatPlate(corner = 16.dp).padding(horizontal = 14.dp, vertical = 8.dp)
                                    .semantics(mergeDescendants = true) { contentDescription = "$earned of ${levels.size * 3} stars" },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Canvas(Modifier.size(22.dp)) { painter.drawStarShape(this, size.width / 2, size.height / 2, size.width / 2, GemColors.Star) }
                                Text("$earned/${levels.size * 3}", Modifier.padding(start = 6.dp), color = androidx.compose.ui.graphics.Color.White, style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    } else {
                        Text(
                            "Couldn't load any levels. Try restarting the app.", Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            color = GemColors.Danger, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
                        )
                    }
                    if (errors.isNotEmpty()) {
                        Spacer(Modifier.height(16.dp))
                        Text(errors.first() + if (errors.size > 1) " (+${errors.size - 1} more)" else "", color = GemColors.Danger, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

internal enum class SettingIcon { Sound, Motion }

/** Small line icons for the settings rows, drawn in code. */
@Composable
private fun SettingGlyph(kind: SettingIcon, c: androidx.compose.ui.graphics.Color, struck: Boolean) {
    Canvas(Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val st = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.09f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
        when (kind) {
            SettingIcon.Sound -> {
                val p = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w * 0.08f, h * 0.38f); lineTo(w * 0.28f, h * 0.38f); lineTo(w * 0.5f, h * 0.2f)
                    lineTo(w * 0.5f, h * 0.8f); lineTo(w * 0.28f, h * 0.62f); lineTo(w * 0.08f, h * 0.62f); close()
                }
                drawPath(p, c)
                drawArc(c, -45f, 90f, false, androidx.compose.ui.geometry.Offset(w * 0.4f, h * 0.3f), androidx.compose.ui.geometry.Size(w * 0.4f, h * 0.4f), style = st)
                drawArc(c, -50f, 100f, false, androidx.compose.ui.geometry.Offset(w * 0.34f, h * 0.14f), androidx.compose.ui.geometry.Size(w * 0.62f, h * 0.72f), style = st)
            }
            SettingIcon.Motion -> {
                drawCircle(c, radius = w * 0.17f, center = androidx.compose.ui.geometry.Offset(w * 0.72f, h * 0.5f))
                for (i in 0..2) {
                    val y = h * (0.27f + i * 0.23f)
                    drawLine(c, androidx.compose.ui.geometry.Offset(w * 0.06f, y), androidx.compose.ui.geometry.Offset(w * (0.38f - i * 0.04f), y), strokeWidth = w * 0.09f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                }
            }
        }
        if (struck) {
            drawLine(androidx.compose.ui.graphics.Color(0xFF1B1F4A), androidx.compose.ui.geometry.Offset(w * 0.12f, h * 0.9f), androidx.compose.ui.geometry.Offset(w * 0.9f, h * 0.1f), strokeWidth = w * 0.2f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(c, androidx.compose.ui.geometry.Offset(w * 0.12f, h * 0.9f), androidx.compose.ui.geometry.Offset(w * 0.9f, h * 0.1f), strokeWidth = w * 0.09f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
    }
}

/** Round icon toggle: teal ring and bright glyph when on, dim glyph with a slash when off. */
@Composable
internal fun SettingButton(label: String, icon: SettingIcon, checked: Boolean, onChange: (Boolean) -> Unit) {
    val white = androidx.compose.ui.graphics.Color.White
    Box(
        Modifier
            .size(48.dp)
            .background(white.copy(alpha = if (checked) 0.16f else 0.08f), androidx.compose.foundation.shape.CircleShape)
            .border(2.dp, if (checked) GemColors.SoftTeal else white.copy(alpha = 0.18f), androidx.compose.foundation.shape.CircleShape)
            .clickable(role = Role.Switch) { onChange(!checked) }
            .semantics { contentDescription = "$label, ${if (checked) "on" else "off"}" },
        contentAlignment = Alignment.Center,
    ) {
        SettingGlyph(icon, if (checked) white else GemColors.TextDim.copy(alpha = 0.7f), struck = !checked)
    }
}
