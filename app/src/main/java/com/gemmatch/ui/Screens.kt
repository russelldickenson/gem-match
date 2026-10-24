package com.gemmatch.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import com.gemmatch.game.model.GemType
import com.gemmatch.game.model.Special
import com.gemmatch.game.ui.CELL_PADDING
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
fun BackdropBox(content: @Composable () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(GemColors.BackdropLight, GemColors.Backdrop))).systemBarsPadding(),
    ) { content() }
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
    BackdropBox {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))
            val painter = LocalGemPainter.current
            val logoGems = remember { listOf(GemType.RUBY, GemType.EMERALD, GemType.SAPPHIRE, GemType.CITRINE) }
            Canvas(Modifier.size(176.dp).semantics { contentDescription = "Four gems: circle, square, triangle and star" }) {
                val cell = size.width / 2f
                val inset = cell * 0.04f
                val radius = androidx.compose.ui.geometry.CornerRadius(cell * 0.18f)
                for (i in 0 until 4) {
                    val r = i / 2
                    val c = i % 2
                    val o = androidx.compose.ui.geometry.Offset(c * cell + inset, r * cell + inset)
                    val sz = androidx.compose.ui.geometry.Size(cell - 2 * inset, cell - 2 * inset)
                    drawRoundRect(if ((r + c) % 2 == 0) GemColors.Cell else GemColors.CellAlt, o, sz, radius)
                    drawRoundRect(GemColors.FrameOutline, o, sz, radius, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f))
                    painter.drawGem(this, logoGems[i], Special.NONE, c * cell + cell / 2, r * cell + cell / 2, cell, 1f, 1f)
                }
            }
            Spacer(Modifier.height(12.dp))
            CartoonText("Gem Match", 54.sp)
            Spacer(Modifier.height(48.dp))
            if (hasLevels) {
                MenuPlate("Play", CartoonGlyph.Play, 72.dp, 84.dp, 0.72f, true, onPlay)
                Spacer(Modifier.height(36.dp))
                MenuPlate("Select level", CartoonGlyph.Grid, 58.dp, 68.dp, 0.6f, false, onLevelSelect)
            } else {
                Text("No levels could be loaded.", color = GemColors.Danger, style = MaterialTheme.typography.bodyLarge)
            }
            if (errors.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text(errors.first() + if (errors.size > 1) " (+${errors.size - 1} more)" else "", color = GemColors.Danger, fontSize = 14.sp, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.weight(1f))
            Column(
                Modifier.fillMaxWidth().flatPlate(corner = 20.dp).padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                ToggleRow("Sound", progress.soundOn, onSound)
                ToggleRow("Reduce motion", progress.reduceMotion, onReduceMotion)
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp).semantics(mergeDescendants = true) { contentDescription = "$label, ${if (checked) "on" else "off"}" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        IosToggle(checked, onChange)
    }
}

@Composable
fun LevelSelect(levels: List<Level>, progress: Progress, onPick: (Int) -> Unit, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    BackdropBox {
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

/** Menu button in the same cartoon style as the dialog buttons, holding a cartoon icon. */
@Composable
private fun MenuPlate(label: String, glyph: CartoonGlyph, iconSize: androidx.compose.ui.unit.Dp, height: androidx.compose.ui.unit.Dp, width: Float, primary: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth(width)
            .height(height)
            .cartoon(corner = 22.dp, border = 4.dp, shadow = 5.dp, top = if (primary) GemColors.BtnTop else GemColors.BtnAltTop, bottom = if (primary) GemColors.BtnBottom else GemColors.BtnAltBottom)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { CartoonIcon(glyph, iconSize) }
}
