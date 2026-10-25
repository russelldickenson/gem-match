package com.gemmatch

import com.gemmatch.TestBoards.level
import com.gemmatch.TestBoards.parse
import com.gemmatch.game.engine.EnginePhase
import com.gemmatch.game.engine.GameEngine
import com.gemmatch.game.engine.GameEvent
import com.gemmatch.game.logic.DeadlockDetector
import com.gemmatch.game.logic.MatchFinder
import com.gemmatch.game.model.Board
import com.gemmatch.game.model.Cell
import com.gemmatch.game.model.GemType
import com.gemmatch.game.model.Goal
import com.gemmatch.game.model.Pos
import com.gemmatch.game.model.Special
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineTest {
    private fun engine(b: Board, moves: Int = 10, goals: List<Goal> = listOf(Goal.Collect(GemType.RUBY, 99))): GameEngine {
        assertFalse("fixture has a pre-existing match\n$b", MatchFinder.hasAnyMatch(b))
        return GameEngine(level(b.rows, b.cols, moves, goals), 5, b)
    }

    private val basic = arrayOf("rrsr", "esce", "ceec", "scse")

    @Test fun invalidSwapUsesNoMove() {
        val e = engine(parse(*basic))
        val steps = e.trySwap(Pos(1, 0), Pos(1, 1))
        assertTrue(steps.single().event is GameEvent.SwapRejected)
        assertEquals(10, e.movesLeft)
    }

    @Test fun validSwapUsesOneMoveAndClears() {
        val e = engine(parse(*basic))
        val steps = e.trySwap(Pos(0, 2), Pos(0, 3))
        assertEquals(9, e.movesLeft)
        assertTrue(steps.any { it.event is GameEvent.GemsCleared })
        assertFalse(MatchFinder.hasAnyMatch(e.board))
        assertEquals(EnginePhase.Idle, e.phase)
    }

    @Test fun boardSettlesWithNoMatchAndValidMove() {
        val e = GameEngine(level(8, 8, 50, listOf(Goal.Collect(GemType.RUBY, 999))))
        repeat(30) {
            val sw = DeadlockDetector.allValidSwaps(e.board).first()
            e.trySwap(sw.first, sw.second)
            assertFalse(MatchFinder.hasAnyMatch(e.board))
            assertTrue(DeadlockDetector.hasValidMove(e.board))
        }
    }

    @Test fun fourMatchCreatesLineGemOnSwapCell() {
        val e = engine(parse("rrsrc", "ecrse", "ceecs", "scsec", "csees"))
        val steps = e.trySwap(Pos(0, 2), Pos(1, 2))
        val sp = steps.map { it.event }.filterIsInstance<GameEvent.SpecialCreated>().single()
        assertEquals(Pos(0, 2), sp.cell)
        assertEquals(Cell.Gem(GemType.RUBY, Special.LINE_H), sp.kind)
    }

    @Test fun fiveInRowCreatesColourBomb() {
        val e = engine(parse("rrcrr", "esrce", "cesec", "scesc", "esces").also { it[1, 3] = Cell.Gem(GemType.CITRINE) })
        val steps = e.trySwap(Pos(0, 2), Pos(1, 2))
        assertTrue(steps.any { (it.event as? GameEvent.SpecialCreated)?.kind == Cell.ColourBomb })
    }

    @Test fun lShapeCreatesTnt() {
        // swap c(2,2) with r(2,3)... column 2 r r r plus row r r: build an L
        val b = parse("rsec", "recs", "crre", "rcse")
        val e = engine(b)
        val steps = e.trySwap(Pos(2, 0), Pos(3, 0))
        assertTrue(steps.any { (it.event as? GameEvent.SpecialCreated)?.kind == Cell.Gem(GemType.RUBY, Special.TNT) })
    }

    @Test fun colourBombClearsAllOfType() {
        val b = parse("*rsc", "ecre", "seec", "rcsr")
        val before = (0 until 4).sumOf { r -> (0 until 4).count { c -> b[r, c] == Cell.Gem(GemType.RUBY) } }
        val e = engine(b)
        e.trySwap(Pos(0, 0), Pos(0, 1))
        assertTrue(e.goals.count(0) >= before)
    }

    @Test fun rockDamagedByAdjacentMatchAndBreaks() {
        val e = engine(parse("rrsr", "2sce", "ceec", "scse"), goals = listOf(Goal.BreakRocks(1)))
        val steps = e.trySwap(Pos(0, 2), Pos(0, 3))
        assertTrue(steps.any { (it.event as? GameEvent.RockDamaged)?.newHp == 1 })

        val e2 = engine(parse("rrsr", "1sce", "ceec", "scse"), goals = listOf(Goal.BreakRocks(1)))
        val s2 = e2.trySwap(Pos(0, 2), Pos(0, 3))
        assertTrue(s2.any { it.event is GameEvent.RockBroken })
        assertEquals(1, e2.goals.count(0))
        assertEquals(0, e2.board.countRocks())
    }

    @Test fun lineGemActivationClearsWholeRowAndHitsRocks() {
        val b = parse("cscesc", "ecrcec", "seesc1", "cresec", "escece")
        b[2, 2] = Cell.Gem(GemType.RUBY, Special.LINE_H)
        val e = engine(b, goals = listOf(Goal.BreakRocks(1)))
        val steps = e.trySwap(Pos(3, 1), Pos(3, 2))
        val cleared = steps.map { it.event }.filterIsInstance<GameEvent.GemsCleared>().first().cells.map { it.pos }
        assertTrue((0 until 5).all { Pos(2, it) in cleared })
        assertTrue(steps.any { it.event is GameEvent.RockBroken })
    }

    @Test fun winAndLose() {
        val win = engine(parse(*basic), goals = listOf(Goal.Collect(GemType.RUBY, 3)))
        val s = win.trySwap(Pos(0, 2), Pos(0, 3))
        assertTrue(s.last().event is GameEvent.LevelWon)
        assertEquals(3, (s.last().event as GameEvent.LevelWon).stars)
        assertEquals(EnginePhase.Won, win.phase)

        val lose = engine(parse(*basic), moves = 1, goals = listOf(Goal.Collect(GemType.RUBY, 99)))
        val l = lose.trySwap(Pos(0, 2), Pos(0, 3))
        assertTrue(l.last().event is GameEvent.LevelLost)
        assertTrue(lose.trySwap(Pos(0, 0), Pos(0, 1)).isEmpty())
    }

    @Test fun cascadesContinueUntilStable() {
        // after clearing, the engine must always end with a match-free board; run many seeds
        repeat(40) { seed ->
            val e = GameEngine(level(8, 8, 80, listOf(Goal.Collect(GemType.RUBY, 9999)), seed = seed.toLong()))
            repeat(20) {
                val sw = DeadlockDetector.allValidSwaps(e.board).first()
                e.trySwap(sw.first, sw.second)
                assertFalse(MatchFinder.hasAnyMatch(e.board))
            }
        }
    }

    @Test fun sameSeedSameResult() {
        fun run(): String {
            val e = GameEngine(level(8, 8, 50, listOf(Goal.Collect(GemType.RUBY, 999)), seed = 42))
            repeat(15) {
                val sw = DeadlockDetector.allValidSwaps(e.board).first()
                e.trySwap(sw.first, sw.second)
            }
            return e.board.toString() + e.goals.counts()
        }
        assertEquals(run(), run())
    }

    @Test fun hintExistsOnSettledBoard() {
        assertTrue(GameEngine(level(8, 8)).findHint() != null)
    }

    private fun tntBoard(rock: Char): Board {
        val b = parse("cscec", "e${rock}sce", "scrse", "esces", "cescE".lowercase())
        b[2, 2] = Cell.Gem(GemType.RUBY, Special.TNT)
        return b
    }

    @Test fun swappingTntBlastsThreeByThreeAndBreaksTwoHitRock() {
        val e = engine(tntBoard('2'), goals = listOf(Goal.BreakRocks(1)))
        val steps = e.trySwap(Pos(2, 2), Pos(2, 1)) // TNT lands at (2,1), next to the rock at (1,1)
        val first = steps.map { it.event }.filterIsInstance<GameEvent.GemsCleared>().first().cells.map { it.pos }.toSet()
        assertEquals(8, first.size) // the 3x3 minus the rock
        assertTrue(Pos(2, 1) in first && Pos(2, 2) in first)
        assertTrue(steps.any { (it.event as? GameEvent.RockBroken)?.cell == Pos(1, 1) })
        assertEquals(1, e.goals.count(0))
        assertEquals(9, e.movesLeft)
    }

    @Test fun tntBlastHitsRocksTwiceNotOnce() {
        val e = engine(tntBoard('3'), goals = listOf(Goal.BreakRocks(1)))
        val steps = e.trySwap(Pos(2, 2), Pos(2, 1))
        assertTrue(steps.any { (it.event as? GameEvent.RockDamaged)?.newHp == 1 })
        assertEquals(0, e.goals.count(0))
    }

    @Test fun twoTntsCannotBeSwapped() {
        val b = tntBoard('2')
        b[2, 1] = Cell.Gem(GemType.EMERALD, Special.TNT)
        val e = engine(b)
        assertTrue(e.trySwap(Pos(2, 2), Pos(2, 1)).single().event is GameEvent.SwapRejected)
        assertEquals(10, e.movesLeft)
    }
}
