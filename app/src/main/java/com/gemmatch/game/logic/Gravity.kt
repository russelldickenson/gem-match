package com.gemmatch.game.logic

import com.gemmatch.game.model.Board
import com.gemmatch.game.model.Cell
import com.gemmatch.game.model.GemType
import com.gemmatch.game.model.Pos
import kotlin.random.Random

data class FallMove(val from: Pos, val to: Pos)
data class Spawn(val to: Pos, val cell: Cell.Gem, val fromRow: Int)

object GravityResolver {
    /**
     * Gems (and colour bombs) fall straight down within each column segment bounded by holes,
     * rocks or the edges. Mutates [board]; returns the moves made.
     */
    fun apply(board: Board): List<FallMove> {
        val moves = ArrayList<FallMove>()
        for (c in 0 until board.cols) {
            var r = board.rows - 1
            while (r >= 0) {
                val cell = board[r, c]
                if (cell is Cell.Hole || cell is Cell.Rock) { r--; continue }
                // segment: from r upward until a barrier
                var write = r
                var read = r
                while (read >= 0 && board[read, c] !is Cell.Hole && board[read, c] !is Cell.Rock) {
                    val x = board[read, c]
                    if (x !is Cell.Empty) {
                        if (write != read) {
                            board[write, c] = x
                            board[read, c] = Cell.Empty
                            moves += FallMove(Pos(read, c), Pos(write, c))
                        }
                        write--
                    }
                    read--
                }
                r = read - 1
            }
        }
        return moves
    }
}

object RefillGenerator {
    /** Fills every Empty cell with a random type that avoids creating an instant match when possible. */
    fun fill(board: Board, types: List<GemType>, rng: Random): List<Spawn> {
        val empties = ArrayList<Pos>()
        for (r in 0 until board.rows) for (c in 0 until board.cols) if (board[r, c] is Cell.Empty) empties += Pos(r, c)
        // spawn distance: number of empties in the same column segment, counted before filling
        val segCount = empties.associateWith { p -> emptiesInSegment(board, p) }
        val spawns = ArrayList<Spawn>()
        for (p in empties) {
            val allowed = types.filter { !wouldMatch(board, p, it) }
            val t = (if (allowed.isEmpty()) types else allowed).random(rng)
            val cell = Cell.Gem(t)
            board[p] = cell
            spawns += Spawn(p, cell, p.row - segCount.getValue(p))
        }
        return spawns
    }

    private fun isBarrier(c: Cell) = c is Cell.Hole || c is Cell.Rock

    private fun emptiesInSegment(board: Board, p: Pos): Int {
        var n = 0
        var r = p.row
        while (r >= 0 && !isBarrier(board[r, p.col])) { if (board[r, p.col] is Cell.Empty) n++; r-- }
        r = p.row + 1
        while (r < board.rows && !isBarrier(board[r, p.col])) { if (board[r, p.col] is Cell.Empty) n++; r++ }
        return n
    }

    private fun wouldMatch(board: Board, p: Pos, t: GemType): Boolean {
        fun run(dr: Int, dc: Int): Int {
            var n = 0
            var r = p.row + dr
            var c = p.col + dc
            while (board.gemTypeAt(r, c) == t) { n++; r += dr; c += dc }
            return n
        }
        return run(0, -1) + run(0, 1) + 1 >= 3 || run(-1, 0) + run(1, 0) + 1 >= 3
    }
}

object Shuffler {
    /** Reshuffles movable pieces so the board has no matches and at least one valid swap. */
    fun shuffle(board: Board, types: List<GemType>, rng: Random): Board {
        val slots = ArrayList<Pos>()
        val pieces = ArrayList<Cell>()
        board.forEach { p, c ->
            if (c is Cell.Gem || c is Cell.ColourBomb) { slots += p; pieces += c }
        }
        repeat(300) {
            val b = board.copy()
            val order = pieces.shuffled(rng)
            slots.forEachIndexed { i, p -> b[p] = order[i] }
            if (!MatchFinder.hasAnyMatch(b) && DeadlockDetector.hasValidMove(b)) return b
        }
        // fallback: regenerate plain gems from scratch, keeping bombs and line gems out
        repeat(2000) {
            val b = board.copy()
            slots.forEach { b[it] = Cell.Empty }
            RefillGenerator.fill(b, types, rng)
            if (!MatchFinder.hasAnyMatch(b) && DeadlockDetector.hasValidMove(b)) return b
        }
        return board
    }
}
