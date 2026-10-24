package com.gemmatch.game.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.gemmatch.game.engine.GameEvent
import com.gemmatch.game.engine.Step
import com.gemmatch.game.model.Board
import com.gemmatch.game.model.Cell
import com.gemmatch.game.model.Pos
import com.gemmatch.ui.theme.GemColors
import kotlin.math.PI
import kotlin.math.sin

/** Stateless board drawing. Uses indexed loops and no per-frame object creation. */
class BoardRenderer(private val painter: GemPainter, private val art: GemArt) {
    private val borderStroke = Stroke(width = 1.5f)
    private var cell = 0f
    private var margin = 0f

    private fun px(col: Float) = margin + (col + 0.5f) * cell
    private fun py(row: Float) = margin + (row + 0.5f) * cell
    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
    private fun ease(t: Float) = t * t * (3f - 2f * t)

    private fun fallEase(t: Float): Float =
        if (t < 0.85f) { val u = t / 0.85f; u * u } else { val u = (t - 0.85f) / 0.15f; 1f - 0.04f * sin(PI * u).toFloat() }

    fun draw(
        s: DrawScope, cellPx: Float, base: Board, step: Step?, t: Float,
        hint: Pair<Pos, Pos>?, hintPulse: Float, selected: Pos?, sparkles: Boolean,
    ) {
        cell = cellPx
        margin = cellPx * MARGIN_FRACTION
        drawPanel(s, base)
        val left = margin
        val top = margin
        s.clipRect(left, top, left + base.cols * cell, top + base.rows * cell) {
            drawPieces(this, base, step, t, if (step == null) hint else null, hintPulse, sparkles)
        }
        if (selected != null && step == null) {
            val x = margin + selected.col * cell
            val y = margin + selected.row * cell
            s.drawRoundRect(
                GemColors.Accent, Offset(x + 2f, y + 2f), Size(cell - 4f, cell - 4f),
                CornerRadius(cell * 0.2f), style = Stroke(width = cell * 0.06f),
            )
        }
    }

    private var frameBrush: Brush? = null
    private var frameBrushH = 0f

    private fun drawPanel(s: DrawScope, b: Board) {
        val w = b.cols * cell + 2 * margin
        val h = b.rows * cell + 2 * margin
        val panel = art.gridPanel
        if (panel != null) {
            s.drawImage(panel, srcSize = IntSize(panel.width, panel.height), dstOffset = IntOffset.Zero, dstSize = IntSize(w.toInt(), h.toInt()))
        } else {
            // cartoon frame: hard drop shadow, thick dark outline, bright gradient body with a glossy streak, dark lip, navy well
            val sh = cell * SHADOW_FRACTION
            val o = cell * 0.07f
            val lip = cell * 0.24f
            val well = lip + cell * 0.05f
            if (frameBrush == null || frameBrushH != h) {
                frameBrushH = h
                frameBrush = Brush.verticalGradient(listOf(GemColors.FrameTop, GemColors.FrameBottom), startY = 0f, endY = h)
            }
            s.drawRoundRect(GemColors.FrameShadow, Offset(0f, sh), Size(w, h), CornerRadius(cell * 0.42f))
            s.drawRoundRect(GemColors.FrameOutline, Offset.Zero, Size(w, h), CornerRadius(cell * 0.42f))
            s.drawRoundRect(frameBrush!!, Offset(o, o), Size(w - 2 * o, h - 2 * o), CornerRadius(cell * 0.36f))
            s.drawRoundRect(Color.White, Offset(o * 2.4f, o * 1.9f), Size(w - o * 4.8f, cell * 0.06f), CornerRadius(cell * 0.03f), alpha = 0.6f)
            s.drawRoundRect(Color.White, Offset(o * 1.9f, o * 2.4f), Size(cell * 0.05f, cell * 0.5f), CornerRadius(cell * 0.03f), alpha = 0.6f)
            s.drawRoundRect(GemColors.FrameOutline, Offset(lip, lip), Size(w - 2 * lip, h - 2 * lip), CornerRadius(cell * 0.2f))
            s.drawRoundRect(GemColors.Panel, Offset(well, well), Size(w - 2 * well, h - 2 * well), CornerRadius(cell * 0.16f))
            val inset = cell * 0.04f
            val radius = CornerRadius(cell * 0.18f)
            for (r in 0 until b.rows) for (c in 0 until b.cols) {
                if (b[r, c] is Cell.Hole) continue
                val co = Offset(margin + c * cell + inset, margin + r * cell + inset)
                val sz = Size(cell - 2 * inset, cell - 2 * inset)
                s.drawRoundRect(if ((r + c) % 2 == 0) GemColors.Cell else GemColors.CellAlt, co, sz, radius)
                s.drawRoundRect(GemColors.CellBorder, co, sz, radius, style = borderStroke)
            }
        }
    }

    private fun isHint(hint: Pair<Pos, Pos>?, r: Int, c: Int) =
        hint != null && ((hint.first.row == r && hint.first.col == c) || (hint.second.row == r && hint.second.col == c))

    /** Draws all non-empty cells of [b], skipping two cells and flagging hint cells. */
    private fun statics(
        s: DrawScope, b: Board, hint: Pair<Pos, Pos>?, pulse: Float,
        skipA: Pos? = null, skipB: Pos? = null, moves: List<com.gemmatch.game.logic.FallMove>? = null,
        spawns: List<com.gemmatch.game.logic.Spawn>? = null,
    ) {
        for (r in 0 until b.rows) for (c in 0 until b.cols) {
            val cellV = b[r, c]
            if (cellV is Cell.Empty || cellV is Cell.Hole) continue
            if (skipA != null && skipA.row == r && skipA.col == c) continue
            if (skipB != null && skipB.row == r && skipB.col == c) continue
            if (moves != null && isDest(moves, r, c)) continue
            if (spawns != null && isSpawn(spawns, r, c)) continue
            val sc = if (isHint(hint, r, c)) 1f + 0.12f * pulse else 1f
            painter.drawPiece(s, cellV, px(c.toFloat()), py(r.toFloat()), cell, sc)
        }
    }

    private fun isDest(m: List<com.gemmatch.game.logic.FallMove>, r: Int, c: Int): Boolean {
        for (i in m.indices) if (m[i].to.row == r && m[i].to.col == c) return true
        return false
    }

    private fun isSpawn(m: List<com.gemmatch.game.logic.Spawn>, r: Int, c: Int): Boolean {
        for (i in m.indices) if (m[i].to.row == r && m[i].to.col == c) return true
        return false
    }

    private fun drawPieces(s: DrawScope, base: Board, step: Step?, t: Float, hint: Pair<Pos, Pos>?, pulse: Float, sparkles: Boolean) {
        if (step == null) { statics(s, base, hint, pulse); return }
        val after = step.board
        when (val e = step.event) {
            is GameEvent.SwapAccepted -> swapAnim(s, base, after, e.from, e.to, ease(t))
            is GameEvent.SwapRejected -> swapAnim(s, base, after, e.from, e.to, ease(sin(PI * t).toFloat()))
            is GameEvent.GemsCleared -> {
                statics(s, after, null, 0f)
                val grow = t < 0.4f
                val sc = if (grow) 1f + 0.15f * (t / 0.4f) else 1.15f * (1f - (t - 0.4f) / 0.6f)
                val alpha = if (grow) 1f else 1f - (t - 0.4f) / 0.6f
                for (r in 0 until base.rows) for (c in 0 until base.cols) {
                    val was = base[r, c]
                    if (after[r, c] is Cell.Empty && (was is Cell.Gem || was is Cell.ColourBomb)) {
                        painter.drawPiece(s, was, px(c.toFloat()), py(r.toFloat()), cell, sc, alpha)
                        if (sparkles) painter.drawSparkle(s, px(c.toFloat()), py(r.toFloat()), cell, t)
                    }
                }
            }
            is GameEvent.SpecialCreated -> {
                statics(s, after, null, 0f, skipA = e.cell)
                val sc = 1f + 0.2f * sin(PI * t).toFloat()
                painter.drawPiece(s, after[e.cell], px(e.cell.col.toFloat()), py(e.cell.row.toFloat()), cell, sc)
            }
            is GameEvent.RockDamaged -> {
                statics(s, after, null, 0f, skipA = e.cell)
                val sc = 1f - 0.08f * sin(PI * t).toFloat()
                painter.drawPiece(s, after[e.cell], px(e.cell.col.toFloat()), py(e.cell.row.toFloat()), cell, sc)
            }
            is GameEvent.RockBroken -> {
                statics(s, after, null, 0f)
                val rock = base[e.cell] as? Cell.Rock
                painter.drawRock(s, rock?.hp ?: 1, px(e.cell.col.toFloat()), py(e.cell.row.toFloat()), cell, 1f + 0.15f * t, 1f - t, broken = true)
            }
            is GameEvent.GemsFell -> {
                statics(s, after, null, 0f, moves = e.moves)
                val ft = fallEase(t)
                for (i in e.moves.indices) {
                    val m = e.moves[i]
                    painter.drawPiece(s, after[m.to], px(m.to.col.toFloat()), lerp(py(m.from.row.toFloat()), py(m.to.row.toFloat()), ft), cell)
                }
            }
            is GameEvent.GemsSpawned -> {
                statics(s, after, null, 0f, spawns = e.spawns)
                val ft = fallEase(t)
                for (i in e.spawns.indices) {
                    val sp = e.spawns[i]
                    painter.drawPiece(s, sp.cell, px(sp.to.col.toFloat()), lerp(py(sp.fromRow.toFloat()), py(sp.to.row.toFloat()), ft), cell)
                }
            }
            GameEvent.BoardShuffled -> {
                val half = t < 0.5f
                val b = if (half) base else after
                val k = ease(if (half) t * 2f else (t - 0.5f) * 2f)
                val sc = if (half) 1f - 0.5f * k else 0.5f + 0.5f * k
                val a = if (half) 1f - k else k
                for (r in 0 until b.rows) for (c in 0 until b.cols) {
                    val v = b[r, c]
                    if (v is Cell.Gem || v is Cell.ColourBomb) painter.drawPiece(s, v, px(c.toFloat()), py(r.toFloat()), cell, sc, a)
                    else if (v is Cell.Rock) painter.drawPiece(s, v, px(c.toFloat()), py(r.toFloat()), cell)
                }
            }
            else -> statics(s, after, null, 0f)
        }
    }

    private fun swapAnim(s: DrawScope, base: Board, after: Board, a: Pos, b: Pos, e: Float) {
        statics(s, if (after === base) base else after, null, 0f, skipA = a, skipB = b)
        painter.drawPiece(s, base[a], lerp(px(a.col.toFloat()), px(b.col.toFloat()), e), lerp(py(a.row.toFloat()), py(b.row.toFloat()), e), cell)
        painter.drawPiece(s, base[b], lerp(px(b.col.toFloat()), px(a.col.toFloat()), e), lerp(py(b.row.toFloat()), py(a.row.toFloat()), e), cell)
    }

    companion object {
        const val MARGIN_FRACTION = 0.38f
        /** Extra canvas height below the board for the frame's hard drop shadow. */
        const val SHADOW_FRACTION = 0.07f
    }
}
