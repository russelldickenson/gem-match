package com.gemmatch.game.logic

import com.gemmatch.game.model.Goal
import com.gemmatch.game.model.GemType

class GoalTracker(val goals: List<Goal>) {
    private val progress = IntArray(goals.size)

    fun count(i: Int) = minOf(progress[i], goals[i].count)
    fun counts(): List<Int> = goals.indices.map { count(it) }

    /** Returns indices of goals whose displayed count changed. */
    fun gemsCleared(type: GemType, n: Int): List<Int> = bump(n) { it is Goal.Collect && it.gem == type }
    fun rocksBroken(n: Int): List<Int> = bump(n) { it is Goal.BreakRocks }
    fun iceBroken(n: Int): List<Int> = bump(n) { it is Goal.BreakIce }

    private fun bump(n: Int, match: (Goal) -> Boolean): List<Int> {
        val changed = ArrayList<Int>()
        for (i in goals.indices) if (match(goals[i])) {
            val before = count(i)
            progress[i] += n
            if (count(i) != before) changed += i
        }
        return changed
    }

    fun isComplete() = goals.indices.all { count(it) >= goals[it].count }
}

object StarRating {
    fun rate(movesLeft: Int, startMoves: Int): Int = when {
        movesLeft * 100 >= startMoves * 40 -> 3
        movesLeft * 100 >= startMoves * 20 -> 2
        else -> 1
    }
}
