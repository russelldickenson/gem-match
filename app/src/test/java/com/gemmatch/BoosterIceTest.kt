package com.gemmatch

import com.gemmatch.TestBoards.level
import com.gemmatch.TestBoards.parse
import com.gemmatch.game.engine.EnginePhase
import com.gemmatch.game.engine.GameEngine
import com.gemmatch.game.engine.GameEvent
import com.gemmatch.game.logic.DeadlockDetector
import com.gemmatch.game.logic.MatchFinder
import com.gemmatch.game.model.Board
import com.gemmatch.game.model.Goal
import com.gemmatch.game.model.LevelParser
import com.gemmatch.game.model.Pos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BoosterIceTest {
    private val basic = arrayOf("rrsr", "esce", "ceec", "scse")

    private fun engine(b: Board, goals: List<Goal> = listOf(Goal.Collect(com.gemmatch.game.model.GemType.RUBY, 99))) =
        GameEngine(level(b.rows, b.cols, 10, goals), 5, b)

    @Test fun iceDamagesThenBreaksWhenItsTileClears() {
        val b = parse(*basic)
        b.setIce(Pos(0, 0), 1)
        b.setIce(Pos(0, 1), 2)
        val e = engine(b, listOf(Goal.BreakIce(1)))
        val steps = e.trySwap(Pos(0, 2), Pos(0, 3))
        assertTrue(steps.any { (it.event as? GameEvent.IceBroken)?.cell == Pos(0, 0) })
        assertTrue(steps.any { (it.event as? GameEvent.IceDamaged)?.newHp == 1 })
        assertEquals(1, e.goals.count(0))
        assertEquals(0, e.board.iceAt(Pos(0, 0)))
        assertEquals(1, e.board.iceAt(Pos(0, 1)))
    }

    @Test fun iceStaysPutWhileGemsFallThrough() {
        val b = parse(*basic)
        b.setIce(Pos(3, 3), 2)
        val e = engine(b)
        e.trySwap(Pos(0, 2), Pos(0, 3))
        assertEquals(2, e.board.iceAt(Pos(3, 3)))
    }

    @Test fun hammerSmashesGemWithoutCostingAMove() {
        val e = engine(parse(*basic))
        val steps = e.useHammer(Pos(3, 3))
        assertTrue(steps.first().event is GameEvent.HammerUsed)
        assertEquals(10, e.movesLeft)
        assertFalse(MatchFinder.hasAnyMatch(e.board))
        assertEquals(EnginePhase.Idle, e.phase)
    }

    @Test fun hammerBreaksEvenAThreeHitRock() {
        val e = engine(parse("rrsr", "3sce", "ceec", "scse"), listOf(Goal.BreakRocks(1)))
        val steps = e.useHammer(Pos(1, 0))
        assertTrue(steps.any { it.event is GameEvent.RockBroken })
        assertEquals(EnginePhase.Won, e.phase)
    }

    @Test fun hammerIgnoresHolesAndEmptyCells() {
        val e = engine(parse("#rsr", "esce", "ceec", "scse"))
        assertTrue(e.useHammer(Pos(0, 0)).isEmpty())
        assertTrue(e.useHammer(Pos(9, 9)).isEmpty())
    }

    @Test fun shuffleKeepsMovesAndIceAndLeavesAPlayableBoard() {
        val b = parse("rresrc", "esceae", "ceecsc", "scseas", "rcaeer", "seaseo")
        b.setIce(Pos(2, 2), 1)
        val e = engine(b)
        val steps = e.useShuffle()
        assertTrue(steps.single().event is GameEvent.BoardShuffled)
        assertEquals(10, e.movesLeft)
        assertEquals(1, e.board.countIce())
        assertFalse(MatchFinder.hasAnyMatch(e.board))
        assertTrue(DeadlockDetector.hasValidMove(e.board))
    }

    @Test fun boostersAreBlockedOutsideIdle() {
        val e = engine(parse(*basic), listOf(Goal.Collect(com.gemmatch.game.model.GemType.RUBY, 3)))
        e.trySwap(Pos(0, 2), Pos(0, 3)) // wins
        assertEquals(EnginePhase.Won, e.phase)
        assertTrue(e.useHammer(Pos(3, 3)).isEmpty())
        assertTrue(e.useShuffle().isEmpty())
    }

    private fun json(ice: String, goal: String = """{"type":"gem","gem":"ruby","count":3}""") =
        """{"id":1,"rows":5,"cols":5,"moves":9,"gemTypes":["ruby","emerald","sapphire"],"goals":[$goal],"ice":$ice}"""

    @Test fun parserReadsIceAndValidatesIt() {
        val ok = """["1....","..2..",".....",".....","....."]"""
        val lv = LevelParser.parse(json(ok, """{"type":"ice","count":2}""")).getOrThrow()
        assertEquals(listOf(Goal.BreakIce(2)), lv.goals)
        assertTrue(LevelParser.parse(json("""["1...."]""")).isFailure)
        assertTrue(LevelParser.parse(json("""["x....",".....",".....",".....","....."]""")).isFailure)
        assertTrue(LevelParser.parse(json(ok, """{"type":"ice","count":3}""")).isFailure)
    }

    @Test fun parserRejectsIceOnAHole() {
        val j = """{"id":1,"rows":5,"cols":5,"moves":9,"gemTypes":["ruby","emerald","sapphire"],"goals":[{"type":"gem","gem":"ruby","count":3}],
            "layout":["#....",".....",".....",".....","....."],"ice":["1....",".....",".....",".....","....."]}"""
        assertTrue(LevelParser.parse(j).isFailure)
    }
}
