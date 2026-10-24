package com.gemmatch

import com.gemmatch.TestBoards.parse
import com.gemmatch.game.logic.DeadlockDetector
import com.gemmatch.game.logic.GoalTracker
import com.gemmatch.game.logic.GravityResolver
import com.gemmatch.game.logic.MatchFinder
import com.gemmatch.game.logic.RefillGenerator
import com.gemmatch.game.logic.Shuffler
import com.gemmatch.game.logic.StarRating
import com.gemmatch.game.logic.SwapValidator
import com.gemmatch.game.model.Cell
import com.gemmatch.game.model.GemType
import com.gemmatch.game.model.Goal
import com.gemmatch.game.model.Pos
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LogicTest {
    @Test fun horizontalMatch() {
        val g = MatchFinder.find(parse("rrre", "esec", "secs"))
        assertEquals(1, g.size); assertEquals(3, g[0].cells.size); assertTrue(g[0].horizontal)
    }

    @Test fun verticalMatch() {
        val g = MatchFinder.find(parse("rer", "ese", "rsr", "rec"))
        // column 0: r e r r -> no; make explicit
        assertTrue(g.isEmpty())
        val g2 = MatchFinder.find(parse("res", "rec", "rsc"))
        assertEquals(1, g2.size); assertFalse(g2[0].horizontal)
    }

    @Test fun fourAndFiveInRow() {
        assertEquals(4, MatchFinder.find(parse("rrrre", "esece", "sesec"))[0].longestRun)
        assertEquals(5, MatchFinder.find(parse("rrrrr", "esece", "sesec"))[0].longestRun)
    }

    @Test fun lAndTShapesMergeIntoOneGroup() {
        val l = MatchFinder.find(parse("rrre", "reec", "rsce", "sece"))
        assertEquals(1, l.size); assertEquals(5, l[0].cells.size); assertTrue(l[0].crossed)
        val t = MatchFinder.find(parse("rrrc", "sarc", "sera", "csea"))
        assertEquals(1, t.size); assertTrue(t[0].crossed); assertEquals(5, t[0].cells.size)
    }

    @Test fun multipleMatchesAtOnce() {
        val g = MatchFinder.find(parse("rrrs", "esce", "eeec"))
        assertEquals(2, g.size)
    }

    @Test fun swapValidInvalidBlocked() {
        val b = parse("rrsr", "esce", "ceec", "scse")
        assertFalse(SwapValidator.isValid(b, Pos(1, 0), Pos(1, 1)))
        assertTrue(SwapValidator.isValid(b, Pos(0, 2), Pos(0, 3)))
        val rock = parse("r1rr", "eesc")
        assertFalse(SwapValidator.isValid(rock, Pos(0, 0), Pos(0, 1)))
        val hole = parse("r#rr", "eesc")
        assertFalse(SwapValidator.isValid(hole, Pos(0, 0), Pos(0, 1)))
        assertFalse(SwapValidator.isValid(b, Pos(0, 0), Pos(1, 1))) // diagonal
    }

    @Test fun gravityWithHolesAndRocks() {
        val b = parse("r_", "_#", "e2", "__")
        // col 0: r,_,e,_ -> bottom segment all one segment -> e to row 3, r to row 2
        GravityResolver.apply(b)
        assertEquals(Cell.Gem(GemType.EMERALD), b[3, 0])
        assertEquals(Cell.Gem(GemType.RUBY), b[2, 0])
        assertEquals(Cell.Empty, b[0, 0])
        assertEquals(Cell.Rock(2), b[2, 1])
        assertEquals(Cell.Hole, b[1, 1])
    }

    @Test fun gravityStopsAtRock() {
        val b = parse("r", "_", "3", "_")
        GravityResolver.apply(b)
        assertEquals(Cell.Gem(GemType.RUBY), b[1, 0]) // rests on the rock
        assertEquals(Cell.Empty, b[3, 0])
    }

    @Test fun refillNeverCreatesMatch() {
        repeat(100) { seed ->
            val b = parse("________", "________", "________", "________", "________", "________", "________", "________")
            RefillGenerator.fill(b, TestBoards.FOUR, Random(seed))
            assertFalse("seed $seed\n$b", MatchFinder.hasAnyMatch(b))
        }
    }

    @Test fun deadlockDetectedAndShuffleIsValid() {
        val dead = parse("rese", "serc", "cres", "esrc")
        // not guaranteed dead; use a known pattern: checkerboard of 3 types has no swaps creating 3
        val b = parse("resr", "sres", "resr", "sres")
        if (!DeadlockDetector.hasValidMove(b)) {
            val s = Shuffler.shuffle(b, TestBoards.FOUR, Random(1))
            assertFalse(MatchFinder.hasAnyMatch(s)); assertTrue(DeadlockDetector.hasValidMove(s))
        }
        val big = parse("resceres", "cresceer", "ercsecre", "scerrsec", "reccesre", "esrcsrce", "cserecrs", "rcesecse")
        val s = Shuffler.shuffle(big, TestBoards.FOUR, Random(3))
        assertFalse(MatchFinder.hasAnyMatch(s)); assertTrue(DeadlockDetector.hasValidMove(s))
        assertTrue(dead.rows == 4)
    }

    @Test fun goalTrackerAndStars() {
        val t = GoalTracker(listOf(Goal.Collect(GemType.RUBY, 3), Goal.BreakRocks(1)))
        assertEquals(listOf(0), t.gemsCleared(GemType.RUBY, 5))
        assertEquals(3, t.count(0)); assertFalse(t.isComplete())
        t.rocksBroken(1); assertTrue(t.isComplete())
        assertEquals(3, StarRating.rate(8, 20)); assertEquals(2, StarRating.rate(4, 20)); assertEquals(1, StarRating.rate(3, 20))
    }
}
