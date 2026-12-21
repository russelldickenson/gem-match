package com.gemmatch.game.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gemmatch.GemMatchApp
import com.gemmatch.audio.Sfx
import com.gemmatch.data.Booster
import com.gemmatch.game.engine.EnginePhase
import com.gemmatch.game.engine.GameEngine
import com.gemmatch.game.engine.GameEvent
import com.gemmatch.game.engine.Step
import com.gemmatch.game.model.Cell
import com.gemmatch.game.model.Level
import com.gemmatch.game.model.Special
import com.gemmatch.game.model.Pos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface GameDialog {
    data object None : GameDialog
    data object Pause : GameDialog
    data class Won(val stars: Int, val hasNext: Boolean, val reward: com.gemmatch.data.BoosterReward? = null) : GameDialog
    data object Lost : GameDialog
    /** First-time explanation of a mechanic. */
    data class ShowTip(val tip: Tip) : GameDialog
}

data class GameUiState(
    val movesLeft: Int,
    val goalCounts: List<Int>,
    /** Bumped on each goal change so the HUD can pulse that counter. */
    val goalPulse: Pair<Int, Int> = -1 to 0,
    val dialog: GameDialog = GameDialog.None,
    val busy: Boolean = false,
    val message: String? = null,
    val hammers: Int = 0,
    val shuffles: Int = 0,
    /** Hammer is selected: the next board tap smashes that tile. */
    val hammerArmed: Boolean = false,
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

    private val pendingTips = ArrayDeque<Tip>()
    private val seenTips = HashSet<String>()

    init {
        viewModelScope.launch {
            val p = app.progress.progress.first()
            _ui.update { it.copy(hammers = p.hammers, shuffles = p.shuffles) }
            seenTips += p.tipsSeen
            if (level.id == 1) offerTip(Tip.Match)
            if (level.layout.any { row -> row.any { it in "rRS" } }) offerTip(Tip.Rocks)
            if (level.ice.isNotEmpty()) offerTip(Tip.Ice)
            if (level.id >= com.gemmatch.data.BOOSTERS_FROM_LEVEL) offerTip(Tip.Boosters)
            showNextTip()
        }
    }

    fun onSwap(a: Pos, b: Pos) {
        val s = _ui.value
        if (s.busy || s.dialog != GameDialog.None) return
        // Resolve the whole cascade off the main thread so a big cascade or a deadlock shuffle
        // can never drop a frame. busy flips synchronously so input stays locked meanwhile.
        _ui.update { it.copy(busy = true) }
        viewModelScope.launch(Dispatchers.Default) {
            val steps = engine.trySwap(a, b)
            if (steps.isEmpty()) _ui.update { it.copy(busy = false) } else playbackChannel.trySend(steps)
        }
    }

    private fun offerTip(t: Tip) {
        if (t.id !in seenTips && t !in pendingTips) pendingTips += t
    }

    /** Shows the next queued tip when the board is idle and nothing else is open. Marked seen as soon as it shows. */
    private fun showNextTip() {
        val s = _ui.value
        if (s.busy || s.dialog != GameDialog.None || engine.phase != EnginePhase.Idle) return
        val t = pendingTips.removeFirstOrNull() ?: return
        seenTips += t.id
        _ui.update { it.copy(dialog = GameDialog.ShowTip(t), hammerArmed = false) }
        viewModelScope.launch { withContext(NonCancellable) { app.progress.markTipSeen(t.id) } }
    }

    fun dismissTip() {
        _ui.update { if (it.dialog is GameDialog.ShowTip) it.copy(dialog = GameDialog.None) else it }
        showNextTip()
    }

    fun toggleHammer() {
        val s = _ui.value
        if (s.busy || s.dialog != GameDialog.None || s.hammers <= 0) return
        _ui.update { it.copy(hammerArmed = !it.hammerArmed) }
    }

    fun onHammer(p: Pos) {
        val s = _ui.value
        if (!s.hammerArmed || s.busy || s.dialog != GameDialog.None || s.hammers <= 0) return
        _ui.update { it.copy(busy = true, hammerArmed = false) }
        viewModelScope.launch(Dispatchers.Default) {
            val steps = engine.useHammer(p)
            if (steps.isEmpty()) {
                // Tapped a tile the hammer can't break: put the booster back and re-arm.
                _ui.update { it.copy(busy = false, hammerArmed = true) }
                return@launch
            }
            _ui.update { it.copy(hammers = (it.hammers - 1).coerceAtLeast(0)) }
            withContext(NonCancellable) { app.progress.useBooster(Booster.Hammer) }
            playbackChannel.trySend(steps)
        }
    }

    fun onShuffleBooster() {
        val s = _ui.value
        if (s.busy || s.dialog != GameDialog.None || s.shuffles <= 0) return
        val wasArmed = s.hammerArmed
        _ui.update { it.copy(busy = true, hammerArmed = false) }
        viewModelScope.launch(Dispatchers.Default) {
            val steps = engine.useShuffle()
            if (steps.isEmpty()) {
                _ui.update { it.copy(busy = false, hammerArmed = wasArmed) }
                return@launch
            }
            _ui.update { it.copy(shuffles = (it.shuffles - 1).coerceAtLeast(0)) }
            withContext(NonCancellable) { app.progress.useBooster(Booster.Shuffle) }
            playbackChannel.trySend(steps)
        }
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
            is GameEvent.SpecialCreated -> {
                sound.play(Sfx.Special)
                when (val k = e.kind) {
                    Cell.ColourBomb -> offerTip(Tip.ColourBomb)
                    is Cell.Gem -> when (k.special) {
                        Special.LINE_H, Special.LINE_V -> offerTip(Tip.LineGem)
                        Special.TNT -> offerTip(Tip.Tnt)
                        Special.NONE -> {}
                    }
                    else -> {}
                }
            }
            is GameEvent.RockDamaged -> sound.play(Sfx.RockHit)
            is GameEvent.RockBroken -> sound.play(Sfx.RockBreak)
            is GameEvent.IceBroken -> sound.play(Sfx.Ice)
            is GameEvent.IceDamaged -> sound.play(Sfx.IceChip)
            is GameEvent.HammerUsed -> sound.play(Sfx.Hammer)
            is GameEvent.GoalProgress -> _ui.update { st ->
                val counts = st.goalCounts.toMutableList().also { it[e.goalIndex] = e.newCount }
                st.copy(goalCounts = counts, goalPulse = e.goalIndex to ++pulseTick)
            }
            GameEvent.BoardShuffled -> {
                sound.play(Sfx.Shuffle)
                _ui.update { it.copy(message = "Shuffling") }
            }
            else -> {}
        }
    }

    /** Called by the UI when the last step has finished animating. */
    fun onPlaybackFinished() {
        _ui.update { it.copy(busy = false, message = null) }
        when (engine.phase) {
            EnginePhase.Won -> viewModelScope.launch {
                val stars = com.gemmatch.game.logic.StarRating.rate(engine.movesLeft, level.moves)
                var rewardEarned: com.gemmatch.data.BoosterReward? = null
                withContext(NonCancellable) { val reward = app.progress.recordWin(level.id, stars, levelIndex + 2); rewardEarned = reward }
                app.sound.play(Sfx.Win)
                delay(450)
                _ui.update { it.copy(dialog = GameDialog.Won(stars, levelIndex + 1 < levels.size, rewardEarned)) }
            }
            EnginePhase.Lost -> viewModelScope.launch {
                app.sound.play(Sfx.Lose)
                delay(450)
                _ui.update { it.copy(dialog = GameDialog.Lost) }
            }
            else -> showNextTip()
        }
    }

    fun pause() {
        if (_ui.value.dialog == GameDialog.None && engine.phase != EnginePhase.Won && engine.phase != EnginePhase.Lost) {
            _ui.update { it.copy(dialog = GameDialog.Pause) }
        }
    }

    fun resume() { _ui.update { if (it.dialog == GameDialog.Pause) it.copy(dialog = GameDialog.None) else it } }
}
