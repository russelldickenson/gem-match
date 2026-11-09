package com.gemmatch.game.ui

import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gemmatch.game.model.GemType
import com.gemmatch.game.model.Level
import com.gemmatch.game.model.Special
import com.gemmatch.ui.CartoonGlyph
import com.gemmatch.ui.CartoonText
import com.gemmatch.ui.GemButton
import com.gemmatch.ui.LocalGemPainter
import com.gemmatch.ui.PlayButton
import com.gemmatch.ui.SettingButton
import com.gemmatch.ui.SettingIcon
import com.gemmatch.ui.entrance
import com.gemmatch.ui.theme.GemColors

/** Three of the level's gems fanned out above the dialog; the middle one is largest and they breathe slowly. */
@Composable
internal fun HeroGems(types: List<GemType>, reduceMotion: Boolean, modifier: Modifier = Modifier, sad: Boolean = false) {
    val painter = LocalGemPainter.current
    val breathe = if (reduceMotion || sad) null else rememberInfiniteTransition(label = "hero").animateFloat(
        1f, 1.06f, infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "heroBreathe",
    )
    Canvas(modifier.size(220.dp, 96.dp)) {
        if (types.isEmpty()) return@Canvas
        val b = breathe?.value ?: 1f
        val cy = size.height / 2f
        val side = size.height * 0.78f
        // sides first so the middle gem overlaps them
        for ((i, cx, d, rot) in listOf(
            Quad(1, size.width * 0.22f, side, -14f), Quad(2, size.width * 0.78f, side, 14f), Quad(0, size.width * 0.5f, size.height, 0f),
        )) {
            // when sad the gems slump: tipped over further, smaller and faded
            val tilt = if (sad) (if (rot == 0f) 9f else rot * 1.8f) else rot
            rotate(tilt, Offset(cx, cy)) {
                painter.drawGem(this, types[i % types.size], Special.NONE, cx, cy, if (sad) d * 0.88f else d, b, if (sad) 0.72f else 1f)
            }
        }
    }
}

private enum class Leave { Restart, Levels }

private data class Quad(val i: Int, val cx: Float, val d: Float, val rot: Float)

@Composable
internal fun PauseContent(
    level: Level, ui: GameUiState, soundOn: Boolean, reduceMotion: Boolean,
    onSound: (Boolean) -> Unit, onReduceMotion: (Boolean) -> Unit,
    onResume: () -> Unit, onReplay: () -> Unit, onLevelSelect: () -> Unit,
) {
    val motion = !reduceMotion
    CartoonText("Paused", 40.sp)
    Text(
        "Level ${level.id}  ·  ${ui.movesLeft} moves left", color = GemColors.TextDim, fontSize = 15.sp, fontWeight = FontWeight.Bold,
    )
    GoalBar(level, ui, compact = true)
    PlayButton(onResume, Modifier.entrance(120, motion), label = "RESUME", widthFraction = 1f)
    // leaving the attempt asks first, so a stray tap beside RESUME can't throw the level away
    var leaving by remember { mutableStateOf<Leave?>(null) }
    val pending = leaving
    if (pending == null) {
        Row(Modifier.fillMaxWidth().entrance(220, motion), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GemButton("Restart", { leaving = Leave.Restart }, Modifier.weight(1f), primary = false, icon = CartoonGlyph.Replay, compact = true)
            GemButton("Levels", { leaving = Leave.Levels }, Modifier.weight(1f), description = "Level Select", primary = false, icon = CartoonGlyph.Grid, compact = true)
        }
    } else {
        Text(
            if (pending == Leave.Restart) "Restart and lose this attempt?" else "Leave and lose this attempt?",
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GemButton("Cancel", { leaving = null }, Modifier.weight(1f), primary = false, compact = true)
            GemButton(
                if (pending == Leave.Restart) "Restart" else "Leave", if (pending == Leave.Restart) onReplay else onLevelSelect,
                Modifier.weight(1f), compact = true,
                description = if (pending == Leave.Restart) "Yes, restart" else "Yes, leave to level select",
            )
        }
    }
    Row(Modifier.entrance(300, motion), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            SettingButton("Sound", SettingIcon.Sound, soundOn, onSound)
            Text("Sound", color = GemColors.TextDim, fontSize = 14.sp)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            SettingButton("Less motion", SettingIcon.Motion, reduceMotion, onReduceMotion)
            Text("Less motion", color = GemColors.TextDim, fontSize = 14.sp)
        }
    }
}

@Composable
internal fun LostContent(level: Level, ui: GameUiState, reduceMotion: Boolean, onReplay: () -> Unit, onLevelSelect: () -> Unit) {
    val motion = !reduceMotion
    val close = level.goals.indices.all { (ui.goalCounts.getOrElse(it) { 0 }) * 2 >= level.goals[it].count }
    CartoonText("Out of moves", 36.sp)
    Text(
        (if (close) "So close!" else "Give it another go") + "  ·  Level ${level.id}",
        color = GemColors.TextDim, fontSize = 15.sp, fontWeight = FontWeight.Bold,
    )
    GoalBar(level, ui, compact = true)
    PlayButton(
        onReplay, Modifier.entrance(150, motion), label = "TRY AGAIN", widthFraction = 1f,
        glyph = CartoonGlyph.Replay, fontSize = 26.sp,
    )
    GemButton(
        "Levels", onLevelSelect, Modifier.fillMaxWidth().entrance(250, motion), primary = false,
        description = "Level Select", icon = CartoonGlyph.Grid, compact = true,
    )
}
