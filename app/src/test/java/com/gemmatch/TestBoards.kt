package com.gemmatch

import com.gemmatch.game.model.Board
import com.gemmatch.game.model.Cell
import com.gemmatch.game.model.GemType
import com.gemmatch.game.model.Level
import com.gemmatch.game.model.Goal
import com.gemmatch.game.model.Special

/** Letters: r ruby, e emerald, s sapphire, c citrine, a amethyst, o opal; '#' hole; '_' empty; digit = rock hp; '*' bomb. H/V after a letter is not supported; use [set]. */
object TestBoards {
    private val map = mapOf(
        'r' to GemType.RUBY, 'e' to GemType.EMERALD, 's' to GemType.SAPPHIRE,
        'c' to GemType.CITRINE, 'a' to GemType.AMETHYST, 'o' to GemType.OPAL,
    )

    fun parse(vararg rows: String): Board {
        val b = Board(rows.size, rows[0].length)
        rows.forEachIndexed { r, row ->
            row.forEachIndexed { c, ch ->
                b[r, c] = when {
                    ch == '#' -> Cell.Hole
                    ch == '_' -> Cell.Empty
                    ch == '*' -> Cell.ColourBomb
                    ch.isDigit() -> Cell.Rock(ch - '0')
                    else -> Cell.Gem(map.getValue(ch), Special.NONE)
                }
            }
        }
        return b
    }

    val FOUR = listOf(GemType.RUBY, GemType.EMERALD, GemType.SAPPHIRE, GemType.CITRINE)

    fun level(
        rows: Int, cols: Int, moves: Int = 10, goals: List<Goal> = listOf(Goal.Collect(GemType.RUBY, 3)),
        types: List<GemType> = FOUR, seed: Long = 7,
    ) = Level(1, rows, cols, moves, types, goals, List(rows) { ".".repeat(cols) }, seed)
}
