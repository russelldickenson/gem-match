package com.gemmatch.game.logic

import com.gemmatch.game.model.Board
import com.gemmatch.game.model.Cell
import com.gemmatch.game.model.GemType
import com.gemmatch.game.model.Pos
import com.gemmatch.game.model.Special

/** A connected set of matched cells (runs sharing a gem are merged, so L and T shapes are one group). */
data class MatchGroup(
    val type: GemType,
    val cells: Set<Pos>,
    val longestRun: Int,
    /** True when the longest run is horizontal. */
    val horizontal: Boolean,
    /** True when both a horizontal and a vertical run are present (L or T). */
    val crossed: Boolean,
    /** Cells of the longest run, in order. */
    val runCells: List<Pos>,
)

object MatchFinder {
    private class Run(val type: GemType, val cells: List<Pos>, val horizontal: Boolean)

    fun find(board: Board): List<MatchGroup> {
        val runs = ArrayList<Run>()
        for (r in 0 until board.rows) {
            var c = 0
            while (c < board.cols) {
                val t = board.gemTypeAt(r, c)
                if (t == null) { c++; continue }
                var e = c
                while (e + 1 < board.cols && board.gemTypeAt(r, e + 1) == t) e++
                if (e - c + 1 >= 3) runs += Run(t, (c..e).map { Pos(r, it) }, true)
                c = e + 1
            }
        }
        for (c in 0 until board.cols) {
            var r = 0
            while (r < board.rows) {
                val t = board.gemTypeAt(r, c)
                if (t == null) { r++; continue }
                var e = r
                while (e + 1 < board.rows && board.gemTypeAt(e + 1, c) == t) e++
                if (e - r + 1 >= 3) runs += Run(t, (r..e).map { Pos(it, c) }, false)
                r = e + 1
            }
        }
        // merge runs of the same type that share a cell
        val groups = ArrayList<MutableList<Run>>()
        for (run in runs) {
            val hit = groups.filter { g -> g[0].type == run.type && g.any { o -> o.cells.any { it in run.cells } } }
            if (hit.isEmpty()) {
                groups += mutableListOf(run)
            } else {
                val first = hit[0]
                first += run
                for (other in hit.drop(1)) { first += other; groups.remove(other) }
            }
        }
        return groups.map { g ->
            val longest = g.maxByOrNull { it.cells.size }!!
            MatchGroup(
                type = g[0].type,
                cells = g.flatMap { it.cells }.toSet(),
                longestRun = longest.cells.size,
                horizontal = longest.horizontal,
                crossed = g.any { it.horizontal } && g.any { !it.horizontal },
                runCells = longest.cells,
            )
        }
    }

    fun hasAnyMatch(board: Board) = find(board).isNotEmpty()

    /** Cheap check: does the gem at [p] sit in a run of 3+? */
    fun hasMatchAt(board: Board, p: Pos): Boolean {
        val t = board.gemTypeAt(p.row, p.col) ?: return false
        var h = 1
        var c = p.col - 1
        while (board.gemTypeAt(p.row, c) == t) { h++; c-- }
        c = p.col + 1
        while (board.gemTypeAt(p.row, c) == t) { h++; c++ }
        if (h >= 3) return true
        var v = 1
        var r = p.row - 1
        while (board.gemTypeAt(r, p.col) == t) { v++; r-- }
        r = p.row + 1
        while (board.gemTypeAt(r, p.col) == t) { v++; r++ }
        return v >= 3
    }
}

object SwapValidator {
    fun canSwapCells(board: Board, a: Pos, b: Pos): Boolean {
        if (!board.inBounds(a) || !board.inBounds(b) || !a.isAdjacent(b)) return false
        return isMovable(board[a]) && isMovable(board[b])
    }

    private fun isMovable(c: Cell) = c is Cell.Gem || c is Cell.ColourBomb

    fun isValid(board: Board, a: Pos, b: Pos): Boolean {
        if (!canSwapCells(board, a, b)) return false
        val ca = board[a]
        val cb = board[b]
        if (ca is Cell.ColourBomb && cb is Cell.ColourBomb) return false // out of scope for v1
        if (ca is Cell.ColourBomb || cb is Cell.ColourBomb) return true
        val tntA = ca is Cell.Gem && ca.special == Special.TNT
        val tntB = cb is Cell.Gem && cb.special == Special.TNT
        if (tntA && tntB) return false // combined specials are out of scope for v1
        if (tntA || tntB) return true // swapping a TNT always detonates it
        board[a] = cb; board[b] = ca
        val ok = MatchFinder.hasMatchAt(board, a) || MatchFinder.hasMatchAt(board, b)
        board[a] = ca; board[b] = cb
        return ok
    }
}

object DeadlockDetector {
    fun allValidSwaps(board: Board, stopAtFirst: Boolean = false): List<Pair<Pos, Pos>> {
        val out = ArrayList<Pair<Pos, Pos>>()
        for (r in 0 until board.rows) for (c in 0 until board.cols) {
            val a = Pos(r, c)
            for (b in listOf(Pos(r, c + 1), Pos(r + 1, c))) {
                if (SwapValidator.isValid(board, a, b)) {
                    out += a to b
                    if (stopAtFirst) return out
                }
            }
        }
        return out
    }

    fun hasValidMove(board: Board) = allValidSwaps(board, stopAtFirst = true).isNotEmpty()
}
