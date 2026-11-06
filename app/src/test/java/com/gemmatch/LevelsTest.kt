package com.gemmatch

import com.gemmatch.game.engine.GameEngine
import com.gemmatch.game.engine.EnginePhase
import com.gemmatch.game.logic.DeadlockDetector
import com.gemmatch.game.model.Level
import com.gemmatch.game.model.LevelParser
import java.io.File
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelsTest {
    private val dir = File("src/main/assets/levels")

    private fun loadAll(): List<Level> =
        dir.listFiles { f -> f.name.matches(Regex("level_\\d{3}\\.json")) }!!.sortedBy { it.name }
            .map { LevelParser.parse(it.readText()).getOrThrow() }

    @Test fun parsesExample() {
        val r = LevelParser.parse(File(dir, "level_001.json").readText())
        assertTrue(r.isSuccess); assertEquals(1, r.getOrThrow().id)
    }

    @Test fun badFilesFailGracefully() {
        listOf(
            "not json", "{}", """{"id":1,"moves":0,"gemTypes":["ruby"],"goals":[]}""",
            """{"id":1,"rows":8,"cols":8,"moves":5,"gemTypes":["ruby","emerald","sapphire"],"goals":[{"type":"gem","gem":"opal","count":3}]}""",
            """{"id":1,"rows":8,"cols":8,"moves":5,"gemTypes":["ruby","emerald","sapphire"],"goals":[{"type":"rock","count":3}]}""",
            """{"id":1,"rows":8,"cols":8,"moves":5,"gemTypes":["ruby","emerald","sapphire"],"goals":[{"type":"gem","gem":"ruby","count":3}],"layout":["..."]}""",
        ).forEach { assertTrue(it, LevelParser.parse(it).isFailure) }
    }

    @Test fun hundredLevelsLoad() {
        val ls = loadAll()
        assertEquals(100, ls.size)
        ls.forEachIndexed { i, l -> assertEquals(i + 1, l.id) }
        assertTrue(ls.take(5).all { it.layout.none { row -> row.any { c -> c in "rRS" } } && it.gemTypes.size == 4 })
        assertTrue(ls.drop(5).take(1).all { it.layout.any { row -> row.any { c -> c in "rRS" } } })
        assertTrue(ls.filter { it.id >= 21 }.any { it.ice.isNotEmpty() })
        assertTrue(ls.filter { it.id in 31..50 }.all { it.gemTypes.size == 7 })
        assertTrue(ls.filter { it.id >= 51 }.all { it.gemTypes.size == 8 })
        assertTrue(ls.any { l -> l.goals.any { it is com.gemmatch.game.model.Goal.Collect && it.gem == com.gemmatch.game.model.GemType.TURQUOISE } })
    }

    /** Random bot: 200 runs per level, prints win rate, fails if a level is never won. */
    @Test fun botCanWinEveryLevel() {
        val report = StringBuilder()
        val failures = ArrayList<Int>()
        for (level in loadAll()) {
            var wins = 0
            repeat(200) { run ->
                val e = GameEngine(level, seed = run * 7919L + level.id)
                val bot = Random(run)
                while (e.phase == EnginePhase.Idle) {
                    val swaps = DeadlockDetector.allValidSwaps(e.board)
                    val s = swaps[bot.nextInt(swaps.size)]
                    e.trySwap(s.first, s.second)
                }
                if (e.phase == EnginePhase.Won) wins++
            }
            report.append("level %03d win rate %.1f%%\n".format(level.id, wins / 2.0))
            if (wins == 0) failures += level.id
        }
        println(report)
        assertTrue("Unwinnable levels: $failures\n$report", failures.isEmpty())
    }
}
