package com.gemmatch.game.model

import kotlin.random.Random

enum class GemType(val id: String) {
    RUBY("ruby"), EMERALD("emerald"), SAPPHIRE("sapphire"), CITRINE("citrine"),
    AMETHYST("amethyst"), OPAL("opal"), QUARTZ("quartz"), TURQUOISE("turquoise");

    companion object {
        fun fromId(id: String): GemType? = entries.firstOrNull { it.id == id }
    }
}

enum class Special { NONE, LINE_H, LINE_V, TNT }

data class Pos(val row: Int, val col: Int) {
    fun isAdjacent(o: Pos) = (row == o.row && kotlin.math.abs(col - o.col) == 1) ||
        (col == o.col && kotlin.math.abs(row - o.row) == 1)
}

sealed interface Cell {
    data object Hole : Cell
    data object Empty : Cell
    data class Gem(val type: GemType, val special: Special = Special.NONE) : Cell
    data object ColourBomb : Cell
    data class Rock(val hp: Int) : Cell
}

class Board(val rows: Int, val cols: Int) {
    private val cells = Array<Cell>(rows * cols) { Cell.Empty }

    /** Ice layer under the tiles: 0 none, 1 or 2 = hits left. Lives on the cell, not the piece, so gems fall through it. */
    private val ice = IntArray(rows * cols)

    fun iceAt(p: Pos): Int = ice[p.row * cols + p.col]
    fun setIce(p: Pos, hp: Int) { ice[p.row * cols + p.col] = hp }
    fun countIce(): Int = ice.count { it > 0 }

    operator fun get(p: Pos): Cell = cells[p.row * cols + p.col]
    operator fun get(r: Int, c: Int): Cell = cells[r * cols + c]
    operator fun set(p: Pos, v: Cell) { cells[p.row * cols + p.col] = v }
    operator fun set(r: Int, c: Int, v: Cell) { cells[r * cols + c] = v }

    fun inBounds(r: Int, c: Int) = r in 0 until rows && c in 0 until cols
    fun inBounds(p: Pos) = inBounds(p.row, p.col)

    /** Gem type at (r,c) if it is a plain or line gem, else null. Colour bombs never match. */
    fun gemTypeAt(r: Int, c: Int): GemType? =
        if (!inBounds(r, c)) null else (this[r, c] as? Cell.Gem)?.type

    fun copy(): Board {
        val b = Board(rows, cols)
        cells.copyInto(b.cells)
        ice.copyInto(b.ice)
        return b
    }

    fun forEach(action: (Pos, Cell) -> Unit) {
        for (r in 0 until rows) for (c in 0 until cols) action(Pos(r, c), this[r, c])
    }

    fun countRocks(): Int {
        var n = 0
        for (c in cells) if (c is Cell.Rock) n++
        return n
    }

    override fun equals(other: Any?) =
        other is Board && rows == other.rows && cols == other.cols && cells.contentEquals(other.cells) && ice.contentEquals(other.ice)

    override fun hashCode() = (cells.contentHashCode() * 31 + ice.contentHashCode()) * 31 + rows

    override fun toString() = buildString {
        for (r in 0 until rows) {
            for (c in 0 until cols) append(
                when (val x = this@Board[r, c]) {
                    Cell.Hole -> '#'
                    Cell.Empty -> '_'
                    Cell.ColourBomb -> '*'
                    is Cell.Rock -> ('0' + x.hp)
                    is Cell.Gem -> x.type.id[0].let { ch ->
                        when (x.special) {
                            Special.NONE -> ch.uppercaseChar()
                            else -> ch
                        }
                    }
                }
            )
            append('\n')
        }
    }
}

sealed interface Goal {
    val count: Int
    data class Collect(val gem: GemType, override val count: Int) : Goal
    data class BreakRocks(override val count: Int) : Goal
    /** Clear the tiles on [count] ice cells until the ice is gone. */
    data class BreakIce(override val count: Int) : Goal
}

data class Level(
    val id: Int,
    val rows: Int,
    val cols: Int,
    val moves: Int,
    val gemTypes: List<GemType>,
    val goals: List<Goal>,
    /** Rows of [cols] chars: '.' gem, '#' hole, 'r' 1hp rock, 'R' 2hp rock, 'S' 3hp rock. */
    val layout: List<String>,
    val seed: Long?,
    /** Optional ice layer, rows of [cols] chars: '.' none, '1' one-hit ice, '2' two-hit ice. Empty means no ice. */
    val ice: List<String> = emptyList(),
)

/** Board position helpers shared by the logic classes. */
val DIRS = listOf(Pos(-1, 0), Pos(1, 0), Pos(0, -1), Pos(0, 1))

fun newRandom(seed: Long?): Random = if (seed != null) Random(seed) else Random.Default
