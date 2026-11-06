package com.gemmatch.game.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gemmatch.GemMatchApp
import com.gemmatch.audio.Sfx
import com.gemmatch.game.engine.EnginePhase
import com.gemmatch.game.engine.GameEngine
import com.gemmatch.game.engine.GameEvent
import com.gemmatch.game.engine.Step
import com.gemmatch.game.model.Cell
import com.gemmatch.game.model.Level
import com.gemmatch.game.model.Special
import com.gemmatch.game.model.Pos
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface GameDialog {
    data object None : GameDialog
    data object Pause : GameDialog
    data class Won(val stars: Int, val hasNext: Boolean) : GameDialog
    data object Lost : GameDialog
}

data class GameUiState(
    val movesLeft: Int,
    val goalCounts: List<Int>,
    /** Bumped on each goal change so the HUD can pulse that counter. */
    val goalPulse: Pair<Int, Int> = -1 to 0,
    val dialog: GameDialog = GameDialog.None,
    val busy: Boolean = false,
    val message: String? = null,
)

class GameViewModel(
    private val app: GemMatchApp,
    private val levels: List<Level>,
    val levelIndex: Int,
) : ViewModel() {
    val level: Level = levels[levelIndex]
    val engine = GameEngine(level)

    private val _ui = MutableStateFlow(GameUiState(level.moves, engine.goals.counts()))
    val ui: StateFlow<GameUiState> = _ui.asStateFlow()

    private val playbackChannel = Channel<List<Step>>(Channel.UNLIMITED)
    val playbacks = playbackChannel.receiveAsFlow()

    private var pulseTick = 0

    fun onSwap(a: Pos, b: Pos) {
        val s = _ui.value
        if (s.busy || s.dialog != GameDialog.None) return
        val steps = engine.trySwap(a, b)
        if (steps.isEmpty()) return
        _ui.update { it.copy(busy = true) }
        playbackChannel.trySend(steps)
    }

    fun hint(): Pair<Pos, Pos>? {
        val s = _ui.value
        return if (s.busy || s.dialog != GameDialog.None) null else engine.findHint()
    }

    /** Sound for the strongest special gem that fired in this clear, if any. */
    private fun specialSfx(e: GameEvent.GemsCleared): Sfx? {
        var best: Sfx? = null
        for (c in e.cells) {
            val s = when (val cell = c.cell) {
                Cell.ColourBomb -> Sfx.Bomb
                is Cell.Gem -> when (cell.special) {
                    Special.TNT -> Sfx.Tnt
                    Special.LINE_H, Special.LINE_V -> Sfx.Line
                    Special.NONE -> null
                }
                else -> null
            } ?: continue
            if (best == null || s.ordinal > best.ordinal) best = s
        }
        return best
    }

    fun onStepStart(step: Step) {
        val sound = app.sound
        when (val e = step.event) {
            is GameEvent.SwapAccepted -> { sound.play(Sfx.Swap); _ui.update { it.copy(movesLeft = e.movesLeft) } }
            is GameEvent.SwapRejected -> sound.play(Sfx.Invalid)
            is GameEvent.GemsCleared -> {
                sound.play(Sfx.Clear, e.depth)
                specialSfx(e)?.let { sound.play(it) }
            }
            is GameEvent.SpecialCreated -> sound.play(Sfx.Special)
            is GameEvent.RockDamaged -> sound.play(Sfx.RockHit)
            is GameEvent.RockBroken -> sound.play(Sfx.RockBreak)
            is GameEvent.GoalProgress -> _ui.update { st ->
                val counts = st.goalCounts.toMutableList().also { it[e.goalIndex] = e.newCount }
                st.copy(goalCounts = counts, goalPulse = e.goalIndex to ++pulseTick)
            }
            GameEvent.BoardShuffled -> _ui.update { it.copy(message = "No moves. Shuffling.") }
            else -> {}
        }
    }

    /** Called by the UI when the last step has finished animating. */
    fun onPlaybackFinished() {
        _ui.update { it.copy(busy = false, message = null) }
        when (engine.phase) {
            EnginePhase.Won -> viewModelScope.launch {
                val stars = com.gemmatch.game.logic.StarRating.rate(engine.movesLeft, level.moves)
                withContext(NonCancellable) { app.progress.recordWin(level.id, stars, levelIndex + 2) }
                app.sound.play(Sfx.Win)
                delay(450)
                _ui.update { it.copy(dialog = GameDialog.Won(stars, levelIndex + 1 < levels.size)) }
            }
            EnginePhase.Lost -> viewModelScope.launch {
                app.sound.play(Sfx.Lose)
                delay(450)
                _ui.update { it.copy(dialog = GameDialog.Lost) }
            }
            else -> {}
        }
    }

    fun pause() {
        if (_ui.value.dialog == GameDialog.None && engine.phase != EnginePhase.Won && engine.phase != EnginePhase.Lost) {
            _ui.update { it.copy(dialog = GameDialog.Pause) }
        }
    }

    fun resume() { _ui.update { if (it.dialog == GameDialog.Pause) it.copy(dialog = GameDialog.None) else it } }
}
