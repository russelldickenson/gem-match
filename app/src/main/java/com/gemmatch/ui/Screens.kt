package com.gemmatch.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import com.gemmatch.game.model.GemType
import com.gemmatch.game.model.Special
import com.gemmatch.game.ui.CELL_PADDING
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gemmatch.data.Progress
import com.gemmatch.game.model.Level
import com.gemmatch.ui.theme.GemColors

@Composable
fun BackdropBox(reduceMotion: Boolean, glowY: Float, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        AnimatedBackdrop(reduceMotion, glowY)
        Box(Modifier.fillMaxSize().systemBarsPadding()) { content() }
    }
}

@Composable
fun MainMenu(
    progress: Progress,
    errors: List<String>,
    hasLevels: Boolean,
    onPlay: () -> Unit,
    onLevelSelect: () -> Unit,
    onSound: (Boolean) -> Unit,
    onReduceMotion: (Boolean) -> Unit,
) {
    BackdropBox(reduceMotion = true, glowY = 0.3f) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)) {
                SettingButton("Sound", SettingIcon.Sound, progress.soundOn, onSound)
                SettingButton("Reduce motion", SettingIcon.Motion, progress.reduceMotion, onReduceMotion)
            }
            Spacer(Modifier.weight(1f))
            AnimatedLogo(progress.reduceMotion, Modifier.fillMaxWidth(0.94f))
            Spacer(Modifier.height(48.dp))
            if (hasLevels) {
                PlayButton(onPlay)
                Spacer(Modifier.height(20.dp))
                MenuPlate("Select level", CartoonGlyph.Grid, 30.dp, 56.dp, 0.5f, false, onLevelSelect)
            } else {
                Text("No levels could be loaded.", color = GemColors.Danger, style = MaterialTheme.typography.bodyLarge)
            }
            if (errors.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text(errors.first() + if (errors.size > 1) " (+${errors.size - 1} more)" else "", color = GemColors.Danger, fontSize = 14.sp, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.weight(1f))
        }
    }
}

private enum class SettingIcon { Sound, Motion }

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
private fun SettingButton(label: String, icon: SettingIcon, checked: Boolean, onChange: (Boolean) -> Unit) {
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

@Composable
fun LevelSelect(levels: List<Level>, progress: Progress, onPick: (Int) -> Unit, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    BackdropBox(progress.reduceMotion, glowY = 0.08f) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                GemButton("Back", onBack, primary = false)
                CartoonText("Levels", 40.sp, Modifier.padding(start = 20.dp))
            }
            Spacer(Modifier.height(16.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(levels) { index, level ->
                    val unlocked = progress.isUnlocked(levels, index)
                    val stars = progress.starsFor(level.id)
                    Column(
                        Modifier
                            .aspectRatio(0.9f)
                            .cartoon(
                                corner = 18.dp, border = 3.dp, shadow = 4.dp,
                                top = if (unlocked) GemColors.BtnAltTop else GemColors.LockedTop,
                                bottom = if (unlocked) GemColors.BtnAltBottom else GemColors.LockedBottom,
                            )
                            .clickable(enabled = unlocked, role = Role.Button) { onPick(index) }
                            .semantics {
                                contentDescription = if (unlocked) "Level ${level.id}, $stars of 3 stars" else "Level ${level.id}, locked"
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            "${level.id}", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold,
                            color = if (unlocked) androidx.compose.ui.graphics.Color.White else GemColors.LockedText,
                            style = androidx.compose.ui.text.TextStyle(shadow = androidx.compose.ui.graphics.Shadow(GemColors.FrameOutline, androidx.compose.ui.geometry.Offset(2f, 3f), 0f)),
                        )
                        if (unlocked) StarsRow(stars, 16.dp) else Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

/** Quiet menu button holding a flat icon: a soft teal pill for the main action, a flat navy plate for the other. */
@Composable
private fun MenuPlate(label: String, glyph: CartoonGlyph, iconSize: androidx.compose.ui.unit.Dp, height: androidx.compose.ui.unit.Dp, width: Float, primary: Boolean, onClick: () -> Unit) {
    val shape = Modifier.fillMaxWidth(width).height(height)
    Box(
        (if (primary) shape.softButton(GemColors.SoftTeal, GemColors.SoftTealBorder, corner = 22.dp) else shape.flatPlate(corner = 22.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        CartoonIcon(glyph, iconSize, flatColor = if (primary) androidx.compose.ui.graphics.Color.White else GemColors.FrameTop)
    }
}
