package com.gemmatch

import com.gemmatch.game.engine.EnginePhase
import com.gemmatch.game.engine.GameEngine
import com.gemmatch.game.logic.DeadlockDetector
import com.gemmatch.game.logic.MatchFinder
import com.gemmatch.game.model.Board
import com.gemmatch.game.model.Goal
import com.gemmatch.game.model.Level
import com.gemmatch.game.model.LevelParser
import com.gemmatch.game.model.Pos
import java.io.File
import kotlin.random.Random
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Prints per-level win rates for a random bot and a greedy bot. Run with GEM_DIFFICULTY=1 ./gradlew :app:testDebugUnitTest. */
class DifficultyReportTest {
    private fun loadAll(): List<Level> =
        File("src/main/assets/levels").listFiles { f -> f.name.endsWith(".json") }!!.sortedBy { it.name }
            .map { LevelParser.parse(it.readText()).getOrThrow() }

    /** Immediate clear score of a swap: goal-relevant gems count double, 4+ matches get a bonus. */
    private fun score(board: Board, level: Level, a: Pos, b: Pos): Int {
        val ca = board[a]; val cb = board[b]
        board[a] = cb; board[b] = ca
        val wanted = level.goals.filterIsInstance<Goal.Collect>().map { it.gem }.toSet()
        var s = 0
        for (g in MatchFinder.find(board)) {
            s += g.cells.size * (if (g.type in wanted) 2 else 1)
            if (g.longestRun >= 4 || g.crossed) s += 4
            for (p in g.cells) if (board.iceAt(p) > 0) s += 3
        }
        board[a] = ca; board[b] = cb
        return s
    }

    private fun winRate(level: Level, runs: Int, greedy: Boolean): Double {
        var wins = 0
        repeat(runs) { run ->
            val e = GameEngine(level, seed = run * 7919L + level.id)
            val rnd = Random(run)
            while (e.phase == EnginePhase.Idle) {
                val swaps = DeadlockDetector.allValidSwaps(e.board)
                val pick = if (greedy) swaps.maxByOrNull { score(e.board, level, it.first, it.second) * 100 + rnd.nextInt(100) }!!
                else swaps[rnd.nextInt(swaps.size)]
                e.trySwap(pick.first, pick.second)
            }
            if (e.phase == EnginePhase.Won) wins++
        }
        return 100.0 * wins / runs
    }

    /** Greedy-bot win-rate targets per level: steadily harder, with an easier level every 5th and a hard finale. */
    private val targets = doubleArrayOf(
        99.0, 98.0, 97.0, 96.0, 99.0,
        90.0, 88.0, 86.0, 84.0, 95.0,
        80.0, 78.0, 76.0, 74.0, 90.0,
        70.0, 68.0, 66.0, 64.0, 85.0,
        60.0, 58.0, 56.0, 54.0, 80.0,
        50.0, 48.0, 46.0, 44.0, 38.0,
    )

    /** Levels 31+: win rate drifts from ~70% to ~39%, every 5th level is easier and every 10th a harder zone finale. */
    private fun target(index: Int): Double {
        if (index < targets.size) return targets[index]
        val id = index + 1
        val base = 70.0 - (id - 31) * 0.45
        return when {
            id % 10 == 0 -> base - 6
            id % 5 == 0 -> base + 18
            else -> base
        }
    }

    /** For each level, scans move counts and prints the one whose greedy win rate is closest to its target. */
    @Test fun tune() {
        assumeTrue(System.getenv("GEM_TUNE") != null)
        val sb = StringBuilder("level  target  moves  greedy%\n")
        val from = (System.getenv("GEM_TUNE_FROM") ?: "1").toInt()
        for ((i, l) in loadAll().withIndex()) {
            if (l.id < from) continue
            var best = l.moves
            var bestRate = -1.0
            var bestErr = Double.MAX_VALUE
            for (m in 10..80 step 2) {
                val r = winRate(l.copy(moves = m), 60, true)
                val err = kotlin.math.abs(r - target(i))
                if (err < bestErr) { bestErr = err; best = m; bestRate = r }
            }
            sb.append("%5d  %6.0f  %5d  %7.1f\n".format(l.id, target(i), best, bestRate))
        }
        println("TUNE_REPORT\n$sb")
    }

    @Test fun report() {
        assumeTrue(System.getenv("GEM_DIFFICULTY") != null)
        val sb = StringBuilder("level  moves  types  rocks  random%  greedy%\n")
        for (l in loadAll()) {
            val rocks = l.layout.sumOf { r -> r.count { it in "rRS" } }
            sb.append("%5d  %5d  %5d  %5d  %7.1f  %7.1f\n".format(l.id, l.moves, l.gemTypes.size, rocks, winRate(l, 200, false), winRate(l, 100, true)))
        }
        println("DIFFICULTY_REPORT\n$sb")
    }
}
