package com.gemmatch.game.engine

import com.gemmatch.game.logic.DeadlockDetector
import com.gemmatch.game.logic.GoalTracker
import com.gemmatch.game.logic.GravityResolver
import com.gemmatch.game.logic.MatchFinder
import com.gemmatch.game.logic.MatchGroup
import com.gemmatch.game.logic.RefillGenerator
import com.gemmatch.game.logic.Shuffler
import com.gemmatch.game.logic.StarRating
import com.gemmatch.game.logic.SwapValidator
import com.gemmatch.game.model.Board
import com.gemmatch.game.model.Cell
import com.gemmatch.game.model.DIRS
import com.gemmatch.game.model.Level
import com.gemmatch.game.model.Pos
import com.gemmatch.game.model.Special
import com.gemmatch.game.model.newRandom
import kotlin.random.Random

/**
 * Pure rules engine. [trySwap] applies a whole move (swap, clears, falls, refills, cascades, goal check)
 * instantly and returns the ordered [Step]s for the UI to play back.
 */
class GameEngine(val level: Level, seed: Long? = level.seed, startBoard: Board? = null) {
    private val rng: Random = newRandom(seed)

    var board: Board = startBoard ?: createBoard()
        private set
    var movesLeft: Int = level.moves
        private set
    var phase: EnginePhase = EnginePhase.Idle
        private set
    val goals = GoalTracker(level.goals)

    val startingBoard: Board get() = initial

    private val initial: Board = board.copy()

    private class ClearPlan(
        val clear: Set<Pos>,
        val rockHits: Map<Pos, Int>,
        val sources: Set<Pos>,
        val specials: Map<Pos, Cell>,
    )

    private fun createBoard(): Board {
        repeat(200) {
            val b = Board(level.rows, level.cols)
            for (r in 0 until level.rows) for (c in 0 until level.cols) {
                b[r, c] = when (level.layout[r][c]) {
                    '#' -> Cell.Hole
                    'r' -> Cell.Rock(1)
                    'R' -> Cell.Rock(2)
                    'S' -> Cell.Rock(3)
                    else -> Cell.Empty
                }
            }
            applyIce(b)
            RefillGenerator.fill(b, level.gemTypes, rng)
            if (DeadlockDetector.hasValidMove(b)) return b
        }
        val b = Board(level.rows, level.cols)
        applyIce(b)
        RefillGenerator.fill(b, level.gemTypes, rng)
        return Shuffler.shuffle(b, level.gemTypes, rng)
    }

    private fun applyIce(b: Board) {
        for (r in 0 until minOf(level.rows, level.ice.size)) for (c in 0 until level.cols) {
            val ch = level.ice[r][c]
            if (ch == '1' || ch == '2') b.setIce(Pos(r, c), ch - '0')
        }
    }

    fun findHint(): Pair<Pos, Pos>? = DeadlockDetector.allValidSwaps(board, stopAtFirst = true).firstOrNull()

    fun trySwap(a: Pos, b: Pos): List<Step> {
        if (phase != EnginePhase.Idle) return emptyList()
        if (!SwapValidator.canSwapCells(board, a, b)) return emptyList()
        if (!SwapValidator.isValid(board, a, b)) {
            return listOf(Step(GameEvent.SwapRejected(a, b), board.copy()))
        }
        val steps = ArrayList<Step>()
        phase = EnginePhase.Swapping
        val ca = board[a]
        val cb = board[b]
        board[a] = cb
        board[b] = ca
        movesLeft--
        steps += Step(GameEvent.SwapAccepted(a, b, movesLeft), board.copy())

        phase = EnginePhase.Resolving
        val plan: ClearPlan? = when {
            ca is Cell.ColourBomb && cb is Cell.Gem -> bombPlan(b, cb)
            cb is Cell.ColourBomb && ca is Cell.Gem -> bombPlan(a, ca)
            else -> matchPlan(setOf(a, b), forced = setOfNotNull(a.takeIf { isTnt(board[a]) }, b.takeIf { isTnt(board[b]) }))
        }
        resolveAndFinish(plan, steps)
        return steps
    }

    /** Hammer booster: smashes one gem (a special still fires) or rock. Costs no move. */
    fun useHammer(p: Pos): List<Step> {
        if (phase != EnginePhase.Idle || !board.inBounds(p)) return emptyList()
        val plan = when (board[p]) {
            is Cell.Gem, Cell.ColourBomb -> expand(linkedSetOf(p), setOf(p), emptyMap())
            is Cell.Rock -> ClearPlan(emptySet(), mapOf(p to 3), emptySet(), emptyMap())
            else -> return emptyList()
        }
        val steps = ArrayList<Step>()
        steps += Step(GameEvent.HammerUsed(p), board.copy())
        phase = EnginePhase.Resolving
        resolveAndFinish(plan, steps)
        return steps
    }

    /** Shuffle booster: rearranges the pieces, no move cost. */
    fun useShuffle(): List<Step> {
        if (phase != EnginePhase.Idle) return emptyList()
        board = Shuffler.shuffle(board, level.gemTypes, rng)
        return listOf(Step(GameEvent.BoardShuffled, board.copy()))
    }

    private fun resolveAndFinish(first: ClearPlan?, steps: MutableList<Step>) {
        var plan = first
        var depth = 0
        while (plan != null) {
            apply(plan, depth, steps)
            depth++
            plan = matchPlan(emptySet())
        }
        finish(steps)
    }

    private fun finish(steps: MutableList<Step>) {
        phase = EnginePhase.CheckGoals
        if (goals.isComplete()) {
            phase = EnginePhase.Won
            steps += Step(GameEvent.LevelWon(StarRating.rate(movesLeft, level.moves)), board.copy())
        } else if (movesLeft <= 0) {
            phase = EnginePhase.Lost
            steps += Step(GameEvent.LevelLost, board.copy())
        } else {
            if (!DeadlockDetector.hasValidMove(board)) {
                phase = EnginePhase.ShufflingIfDeadlocked
                board = Shuffler.shuffle(board, level.gemTypes, rng)
                steps += Step(GameEvent.BoardShuffled, board.copy())
            }
            phase = EnginePhase.Idle
        }
    }

    private fun isTnt(c: Cell) = c is Cell.Gem && c.special == Special.TNT

    companion object {
        /** Damage a TNT blast deals to each rock in its 3x3. */
        const val TNT_ROCK_DAMAGE = 2
    }

    // ---- planning -------------------------------------------------------------------------

    private fun bombPlan(bombAt: Pos, target: Cell.Gem): ClearPlan {
        val set = LinkedHashSet<Pos>()
        set += bombAt
        board.forEach { p, c -> if (c is Cell.Gem && c.type == target.type) set += p }
        return expand(set, set.toSet(), emptyMap())
    }

    /** [forced] cells (a swapped TNT) are cleared even when they are not part of a match. */
    private fun matchPlan(swapCells: Set<Pos>, forced: Set<Pos> = emptySet()): ClearPlan? {
        val groups = MatchFinder.find(board)
        if (groups.isEmpty() && forced.isEmpty()) return null
        val clear = LinkedHashSet<Pos>(forced)
        val sources = HashSet<Pos>(forced)
        val specials = LinkedHashMap<Pos, Cell>()
        for (g in groups) {
            sources += g.cells
            val kind = specialFor(g)
            val pivot = if (kind != null) pickPivot(g, swapCells) else null
            if (kind != null && pivot != null) specials[pivot] = kind
            clear += g.cells.filter { it != pivot }
        }
        return expand(clear, sources, specials)
    }

    private fun specialFor(g: MatchGroup): Cell? = when {
        g.longestRun >= 5 -> Cell.ColourBomb
        g.crossed -> Cell.Gem(g.type, Special.TNT)
        g.longestRun == 4 -> Cell.Gem(g.type, if (g.horizontal) Special.LINE_H else Special.LINE_V)
        else -> null
    }

    private fun pickPivot(g: MatchGroup, swapCells: Set<Pos>): Pos? {
        fun plain(p: Pos) = (board[p] as? Cell.Gem)?.special == Special.NONE
        g.cells.firstOrNull { it in swapCells && plain(it) }?.let { return it }
        val mid = g.runCells[g.runCells.size / 2]
        if (plain(mid)) return mid
        return g.cells.firstOrNull { plain(it) }
    }

    /**
     * Chains line gems and TNT in [clear], collecting cleared cells and the damage dealt to rocks by those
     * effects: line gems hit rocks in their row or column for 1, a TNT blast hits rocks in its 3x3 for 2.
     */
    private fun expand(clear: MutableSet<Pos>, sources: Set<Pos>, specials: Map<Pos, Cell>): ClearPlan {
        val hits = LinkedHashMap<Pos, Int>()
        val queue = ArrayDeque(clear)
        fun reach(q: Pos, damage: Int) {
            when (board[q]) {
                is Cell.Gem, Cell.ColourBomb -> if (q !in specials && clear.add(q)) queue.addLast(q)
                is Cell.Rock -> hits[q] = maxOf(hits[q] ?: 0, damage)
                else -> {}
            }
        }
        while (queue.isNotEmpty()) {
            val p = queue.removeFirst()
            val c = board[p] as? Cell.Gem ?: continue
            when (c.special) {
                Special.LINE_H -> for (col in 0 until board.cols) reach(Pos(p.row, col), 1)
                Special.LINE_V -> for (row in 0 until board.rows) reach(Pos(row, p.col), 1)
                Special.TNT -> for (dr in -1..1) for (dc in -1..1) {
                    val q = Pos(p.row + dr, p.col + dc)
                    if (board.inBounds(q)) reach(q, TNT_ROCK_DAMAGE)
                }
                Special.NONE -> {}
            }
        }
        return ClearPlan(clear, hits, sources + clear, specials.filterKeys { it !in clear })
    }

    // ---- applying -------------------------------------------------------------------------

    private fun apply(plan: ClearPlan, depth: Int, steps: MutableList<Step>) {
        val cleared = plan.clear.map { ClearedCell(it, board[it]) }
        for (p in plan.clear) board[p] = Cell.Empty
        if (cleared.isNotEmpty()) steps += Step(GameEvent.GemsCleared(cleared, depth), board.copy())

        val perType = cleared.mapNotNull { (it.cell as? Cell.Gem)?.type }.groupingBy { it }.eachCount()
        for ((t, n) in perType) goalSteps(goals.gemsCleared(t, n), steps)

        var iceBroken = 0
        for (p in plan.clear) {
            val hp = board.iceAt(p)
            if (hp <= 0) continue
            board.setIce(p, hp - 1)
            if (hp == 1) {
                iceBroken++
                steps += Step(GameEvent.IceBroken(p), board.copy())
            } else {
                steps += Step(GameEvent.IceDamaged(p, hp - 1), board.copy())
            }
        }
        if (iceBroken > 0) goalSteps(goals.iceBroken(iceBroken), steps)

        for ((p, kind) in plan.specials) {
            board[p] = kind
            steps += Step(GameEvent.SpecialCreated(p, kind), board.copy())
        }

        // each rock takes the biggest hit it receives this round: 1 from an adjacent clear or a line, 2 from TNT
        val rocks = LinkedHashMap<Pos, Int>(plan.rockHits)
        for (s in plan.sources) for (d in DIRS) {
            val q = Pos(s.row + d.row, s.col + d.col)
            if (board.inBounds(q) && board[q] is Cell.Rock) rocks[q] = maxOf(rocks[q] ?: 0, 1)
        }
        var broken = 0
        for ((p, damage) in rocks) {
            val rock = board[p] as? Cell.Rock ?: continue
            val hp = rock.hp - damage
            if (hp <= 0) {
                board[p] = Cell.Empty
                broken++
                steps += Step(GameEvent.RockBroken(p), board.copy())
            } else {
                board[p] = Cell.Rock(hp)
                steps += Step(GameEvent.RockDamaged(p, hp), board.copy())
            }
        }
        if (broken > 0) goalSteps(goals.rocksBroken(broken), steps)

        val falls = GravityResolver.apply(board)
        if (falls.isNotEmpty()) steps += Step(GameEvent.GemsFell(falls), board.copy())
        val spawns = RefillGenerator.fill(board, level.gemTypes, rng)
        if (spawns.isNotEmpty()) steps += Step(GameEvent.GemsSpawned(spawns), board.copy())
    }

    private fun goalSteps(changed: List<Int>, steps: MutableList<Step>) {
        for (i in changed) steps += Step(GameEvent.GoalProgress(i, goals.count(i)), board.copy())
    }
}
