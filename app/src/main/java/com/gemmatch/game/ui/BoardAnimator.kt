package com.gemmatch.game.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.gemmatch.game.engine.GameEvent
import com.gemmatch.game.engine.Step
import com.gemmatch.game.model.Board
import com.gemmatch.game.model.Cell
import com.gemmatch.game.model.Pos
import com.gemmatch.game.model.Special
import kotlinx.coroutines.delay

/** Plays engine [Step]s one at a time. [progress] runs 0..1 per step; the renderer reads it in the draw phase only. */
class BoardAnimator(initial: Board) {
    var base by mutableStateOf(initial)
        private set
    var step by mutableStateOf<Step?>(null)
        private set
    val progress = Animatable(0f)

    var hint by mutableStateOf<Pair<Pos, Pos>?>(null)
    var selected by mutableStateOf<Pos?>(null)

    /** Shorter animations and no sparkles. */
    var reduceMotion = false

    val sparklesOn get() = !reduceMotion

    suspend fun play(steps: List<Step>, onStepStart: (Step) -> Unit) {
        hint = null
        selected = null
        for (s in steps) {
            val e = s.event
            if (e is GameEvent.GemsCleared && e.depth > 0) delay(scaled(CASCADE_PAUSE_MS.toLong()))
            onStepStart(s)
            val d = scaled(durationMs(s).toLong()).toInt()
            if (d > 0) {
                progress.snapTo(0f)
                step = s
                progress.animateTo(1f, tween(d, easing = LinearEasing))
            }
            base = s.board
            step = null
        }
    }

    private fun scaled(ms: Long) = if (reduceMotion) ms / 2 else ms

    private fun durationMs(s: Step): Int = when (val e = s.event) {
        is GameEvent.SwapAccepted -> 150
        is GameEvent.SwapRejected -> 250
        is GameEvent.GemsCleared -> if (e.cells.any { (it.cell as? Cell.Gem)?.special.let { sp -> sp != null && sp != Special.NONE } }) 550 else 200
        is GameEvent.SpecialCreated -> 140
        is GameEvent.RockDamaged -> 120
        is GameEvent.RockBroken -> 200
        is GameEvent.HammerUsed -> 220
        is GameEvent.IceBroken -> 180
        is GameEvent.GemsFell -> {
            var m = 1
            for (i in e.moves.indices) m = maxOf(m, e.moves[i].to.row - e.moves[i].from.row)
            (FALL_MS_PER_CELL * m * 1.15f).toInt()
        }
        is GameEvent.GemsSpawned -> {
            var m = 1
            for (i in e.spawns.indices) m = maxOf(m, e.spawns[i].to.row - e.spawns[i].fromRow)
            (FALL_MS_PER_CELL * m * 1.15f).toInt()
        }
        GameEvent.BoardShuffled -> 800
        else -> 0
    }

    companion object {
        const val FALL_MS_PER_CELL = 90
        const val CASCADE_PAUSE_MS = 120
    }
}
