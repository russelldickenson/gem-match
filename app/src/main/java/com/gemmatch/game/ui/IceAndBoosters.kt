package com.gemmatch.game.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gemmatch.ui.ActiveNavyKey
import com.gemmatch.ui.NavyKey
import com.gemmatch.ui.arcadeKey
import com.gemmatch.ui.keyPressOffset
import com.gemmatch.ui.theme.GemColors

private val IceLight = Color(0xFFB9E6FF)
private val IceDeep = Color(0xFF6CB8F5)
private val IceEdge = Color(0xFFEAF8FF)

/** Frosted tile drawn under a gem. [hp] 2 is thicker and deeper blue than 1. */
fun DrawScope.drawIceTile(hp: Int, cx: Float, cy: Float, cell: Float, alpha: Float = 1f) {
    val size = cell * 0.92f
    val tl = Offset(cx - size / 2, cy - size / 2)
    val r = CornerRadius(cell * 0.16f)
    drawRoundRect(if (hp >= 2) IceDeep else IceLight, tl, Size(size, size), r, alpha = alpha * 0.75f)
    drawRoundRect(IceEdge, tl, Size(size, size), r, alpha = alpha, style = Stroke(width = cell * if (hp >= 2) 0.1f else 0.06f))
    if (hp >= 2) {
        val inset = cell * 0.14f
        drawRoundRect(
            IceEdge, Offset(tl.x + inset, tl.y + inset), Size(size - 2 * inset, size - 2 * inset),
            CornerRadius(cell * 0.1f), alpha = alpha * 0.7f, style = Stroke(width = cell * 0.03f),
        )
    }
    val w = cell * 0.05f
    drawLine(Color.White, Offset(cx - size * 0.4f, cy - size * 0.1f), Offset(cx - size * 0.1f, cy - size * 0.4f), w, StrokeCap.Round, alpha = alpha * 0.85f)
    drawLine(Color.White, Offset(cx - size * 0.4f, cy + size * 0.12f), Offset(cx - size * 0.28f, cy), w, StrokeCap.Round, alpha = alpha * 0.85f)
}

/** Claw hammer, head up-left of centre. Drawn inside a square of side [size] centred on the canvas. */
fun DrawScope.drawHammerGlyph(color: Color) {
    val s = size.minDimension
    rotate(-40f, Offset(s / 2, s / 2)) {
        drawRoundRect(color, Offset(s * 0.44f, s * 0.3f), Size(s * 0.12f, s * 0.62f), CornerRadius(s * 0.05f))
        drawRoundRect(color, Offset(s * 0.2f, s * 0.12f), Size(s * 0.6f, s * 0.26f), CornerRadius(s * 0.07f))
    }
}

/** Two arrows chasing each other. */
fun DrawScope.drawShuffleGlyph(color: Color) {
    val s = size.minDimension
    val st = Stroke(width = s * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val up = Path().apply { moveTo(s * 0.12f, s * 0.7f); cubicTo(s * 0.4f, s * 0.7f, s * 0.5f, s * 0.3f, s * 0.8f, s * 0.3f) }
    val down = Path().apply { moveTo(s * 0.12f, s * 0.3f); cubicTo(s * 0.4f, s * 0.3f, s * 0.5f, s * 0.7f, s * 0.8f, s * 0.7f) }
    drawPath(up, color, style = st)
    drawPath(down, color, style = st)
    for (y in floatArrayOf(0.3f, 0.7f)) {
        val head = Path().apply {
            moveTo(s * 0.72f, s * (y - 0.14f)); lineTo(s * 0.92f, s * y); lineTo(s * 0.72f, s * (y + 0.14f))
        }
        drawPath(head, color, style = st)
    }
}

@Composable
internal fun BoosterBar(art: GemArt, hammers: Int, shuffles: Int, hammerArmed: Boolean, enabled: Boolean, onHammer: () -> Unit, onShuffle: () -> Unit) {
    androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (hammerArmed) {
            Text(
                "Tap a tile to smash it", Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.titleSmall, color = GemColors.Accent,
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
        ) {
            BoosterButton("Hammer", art.boosterHammer, hammers, hammerArmed, enabled, onHammer) { drawHammerGlyph(it) }
            BoosterButton("Shuffle", art.boosterShuffle, shuffles, false, enabled, onShuffle) { drawShuffleGlyph(it) }
        }
    }
}

@Composable
private fun BoosterButton(name: String, image: androidx.compose.ui.graphics.ImageBitmap?, count: Int, active: Boolean, enabled: Boolean, onClick: () -> Unit, glyph: DrawScope.(Color) -> Unit) {
    val usable = enabled && count > 0
    // the armed hammer can always be tapped again to cancel, even when its last charge is spent
    val tappable = usable || (active && enabled)
    val label = if (active) "Cancel" else name
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press = animateFloatAsState(if (pressed) 1f else 0f, tween(70), label = "keyPress")
    val colors = if (active) ActiveNavyKey else NavyKey
    val wall = 5.dp
    androidx.compose.foundation.layout.Column(
        Modifier
            .clickable(interactionSource = interaction, indication = null, enabled = tappable, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = if (active) "Cancel $name, tap to put it away" else "$name booster, $count left"
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            Modifier
                .height(56.dp)
                .arcadeKey(colors, wall, { press.value })
                .keyPressOffset({ press.value }, wall)
                .padding(start = 12.dp, end = 12.dp, bottom = wall),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (image != null) {
                Canvas(Modifier.size(30.dp)) {
                    drawImage(
                        image, srcSize = androidx.compose.ui.unit.IntSize(image.width, image.height),
                        dstSize = androidx.compose.ui.unit.IntSize(size.width.toInt(), size.height.toInt()),
                        alpha = if (usable || active) 1f else 0.4f,
                    )
                }
            } else {
                Canvas(Modifier.size(24.dp)) { glyph(if (usable || active) colors.label else GemColors.TextDim.copy(alpha = 0.5f)) }
            }
            Text(
                "×$count", style = MaterialTheme.typography.titleSmall,
                color = if (usable || active) colors.label else GemColors.TextDim,
            )
        }
        Text(
            label, Modifier.padding(top = 3.dp), style = MaterialTheme.typography.labelSmall,
            color = if (active) GemColors.Accent else if (usable) Color.White else GemColors.TextDim,
        )
    }
}
