package com.gemmatch.game.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gemmatch.game.model.Level
import com.gemmatch.ui.CartoonGlyph
import com.gemmatch.ui.CartoonText
import com.gemmatch.ui.GemButton
import com.gemmatch.ui.LocalGemPainter
import com.gemmatch.ui.PlayButton
import com.gemmatch.ui.entrance
import com.gemmatch.ui.theme.GemColors
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

private class Piece(val x: Float, val w: Float, val h: Float, val loops: Int, val phase: Float, val spin: Int, val color: Color)

private val confettiColors = listOf(0xFFFF5470, 0xFFFFC53D, 0xFF3DD6B5, 0xFF5B9BFF, 0xFFB18CFF, 0xFFFF8A3D).map { Color(it) }

/** Paper falling the whole height of the window. Every motion loops a whole number of times per cycle, so it never jumps. */
@Composable
internal fun Confetti(modifier: Modifier = Modifier) {
    val pieces = remember {
        val rnd = Random(21)
        List(44) {
            Piece(
                rnd.nextFloat(), 7f + rnd.nextFloat() * 6f, 11f + rnd.nextFloat() * 8f, 1 + rnd.nextInt(2), rnd.nextFloat(),
                (1 + rnd.nextInt(3)) * if (rnd.nextBoolean()) 1 else -1, confettiColors[rnd.nextInt(confettiColors.size)],
            )
        }
    }
    val clock = rememberInfiniteTransition(label = "confetti").animateFloat(
        0f, 1f, infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Restart), label = "confettiClock",
    )
    Canvas(modifier) {
        val t = clock.value
        val margin = 24.dp.toPx()
        for (p in pieces) {
            val y = ((p.phase + t * p.loops) % 1f) * (size.height + 2 * margin) - margin
            val x = p.x * size.width + sin(2 * PI * (t * p.loops + p.phase)).toFloat() * 14.dp.toPx()
            val w = p.w.dp.toPx()
            val h = p.h.dp.toPx()
            rotate(p.spin * t * 360f * p.loops, Offset(x, y)) {
                drawRect(p.color, Offset(x - w / 2, y - h / 2), Size(w, h), alpha = 0.95f)
            }
        }
    }
}

/** Three big stars fanned above the dialog; earned ones pop in one by one over a soft glow. */
@Composable
internal fun WinStars(earned: Int, reduceMotion: Boolean, modifier: Modifier = Modifier) {
    val painter = LocalGemPainter.current
    val scales = List(3) { i -> remember { Animatable(if (reduceMotion || i >= earned) 1f else 0f) } }
    for (i in 0 until 3) LaunchedEffect(reduceMotion) {
        if (!reduceMotion && i < earned) {
            delay(250L * (i + 1))
            scales[i].animateTo(1.3f, tween(170))
            scales[i].animateTo(1f, tween(130))
        }
    }
    Canvas(modifier.size(260.dp, 120.dp).semantics { contentDescription = "$earned of 3 stars" }) {
        val xs = floatArrayOf(0.2f, 0.5f, 0.8f)
        val ys = floatArrayOf(0.6f, 0.44f, 0.6f)
        val rs = floatArrayOf(36.dp.toPx(), 50.dp.toPx(), 36.dp.toPx())
        val rot = floatArrayOf(-16f, 0f, 16f)
        for (i in 0 until 3) {
            val lit = i < earned
            val sc = scales[i].value
            if (lit && sc <= 0f) continue
            val cx = xs[i] * size.width
            val cy = ys[i] * size.height
            val r = rs[i] * sc
            rotate(rot[i], Offset(cx, cy)) {
                if (lit) drawCircle(GemColors.Star, r * 1.55f, Offset(cx, cy), alpha = 0.25f)
                painter.drawStarShape(this, cx, cy + 3.dp.toPx(), r * 1.2f, GemColors.FrameShadow)
                painter.drawStarShape(this, cx, cy, r * 1.2f, GemColors.FrameOutline)
                painter.drawStarShape(this, cx, cy, r, if (lit) GemColors.Star else GemColors.StarOff)
            }
        }
    }
}

@Composable
internal fun WinContent(
    level: Level, won: GameDialog.Won, reduceMotion: Boolean, onNext: () -> Unit, onReplay: () -> Unit, onLevelSelect: () -> Unit,
) {
    val motion = !reduceMotion
    val praise = when (won.stars) { 3 -> "Perfect!"; 2 -> "Great job!"; else -> "Nice!" }
    CartoonText("Level complete", 36.sp)
    Text("$praise  ·  Level ${level.id}", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
    Text(zoneLine(level.id, won.hasNext), color = GemColors.TextDim, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    won.reward?.let {
        Text(
            if (it.intro) "Boosters unlocked! +${it.hammers} Hammer, +${it.shuffles} Shuffle"
            else "+1 ${if (it.hammers > 0) "Hammer" else "Shuffle"} booster earned",
            color = GemColors.Accent, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold,
        )
    }
    if (won.hasNext) {
        PlayButton(onNext, Modifier.entrance(450, motion), label = "NEXT LEVEL", widthFraction = 1f, glyph = CartoonGlyph.Next, fontSize = 24.sp)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        GemButton(
            "Replay", onReplay, Modifier.weight(1f).entrance(560, motion), primary = !won.hasNext,
            icon = CartoonGlyph.Replay, sheen = !won.hasNext, compact = true,
        )
        GemButton(
            "Levels", onLevelSelect, Modifier.weight(1f).entrance(620, motion), primary = false,
            description = "Level Select", icon = CartoonGlyph.Grid, compact = true,
        )
    }
}

/** Distance to the next zone of [com.gemmatch.ui.ZONE_SIZE] levels, for the win dialog. */
private fun zoneLine(levelId: Int, hasNext: Boolean): String {
    if (!hasNext) return "All levels done!"
    val left = com.gemmatch.ui.ZONE_SIZE - levelId % com.gemmatch.ui.ZONE_SIZE
    return when {
        levelId % com.gemmatch.ui.ZONE_SIZE == 0 -> "Zone complete!"
        left == 1 -> "1 more level to the next zone"
        else -> "$left more levels to the next zone"
    }
}
