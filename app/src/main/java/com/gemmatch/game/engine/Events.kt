package com.gemmatch.game.engine

import com.gemmatch.game.logic.FallMove
import com.gemmatch.game.logic.Spawn
import com.gemmatch.game.model.Board
import com.gemmatch.game.model.Cell
import com.gemmatch.game.model.Pos

data class ClearedCell(val pos: Pos, val cell: Cell)

sealed interface GameEvent {
    data class SwapAccepted(val from: Pos, val to: Pos, val movesLeft: Int) : GameEvent
    data class SwapRejected(val from: Pos, val to: Pos) : GameEvent
    /** [depth] is 0 for the player's match, 1+ for cascades. */
    data class GemsCleared(val cells: List<ClearedCell>, val depth: Int) : GameEvent
    data class SpecialCreated(val cell: Pos, val kind: Cell) : GameEvent
    data class RockDamaged(val cell: Pos, val newHp: Int) : GameEvent
    data class RockBroken(val cell: Pos) : GameEvent
    data class IceDamaged(val cell: Pos, val newHp: Int) : GameEvent
    data class IceBroken(val cell: Pos) : GameEvent
    /** Hammer booster smashed the tile at [cell]. */
    data class HammerUsed(val cell: Pos) : GameEvent
    data class GemsFell(val moves: List<FallMove>) : GameEvent
    data class GemsSpawned(val spawns: List<Spawn>) : GameEvent
    data class GoalProgress(val goalIndex: Int, val newCount: Int) : GameEvent
    data object BoardShuffled : GameEvent
    data class LevelWon(val stars: Int) : GameEvent
    data object LevelLost : GameEvent
}

/** An event plus a snapshot of the board after it. The UI animates from the previous snapshot to this one. */
class Step(val event: GameEvent, val board: Board)

enum class EnginePhase { Idle, Swapping, Resolving, CheckGoals, ShufflingIfDeadlocked, Won, Lost }
