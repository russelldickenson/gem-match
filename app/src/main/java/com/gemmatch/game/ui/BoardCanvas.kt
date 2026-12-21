package com.gemmatch.game.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.gemmatch.game.model.Board
import com.gemmatch.game.model.Cell
import com.gemmatch.game.model.Pos
import kotlin.math.abs

/**
 * The board. [cellDp] is the cell edge; the canvas adds a panel margin around the grid.
 * Taps select-then-swap, drags past a third of a cell swap with the neighbour in that direction.
 */
@Composable
fun BoardCanvas(
    animator: BoardAnimator,
    renderer: BoardRenderer,
    rows: Int,
    cols: Int,
    cellDp: Dp,
    inputEnabled: Boolean,
    hammerArmed: Boolean,
    onSwap: (Pos, Pos) -> Unit,
    onHammer: (Pos) -> Unit,
    onInteract: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val cellPx = with(density) { cellDp.toPx() }
    val marginPx = cellPx * BoardRenderer.MARGIN_FRACTION
    val widthDp = with(density) { (cols * cellPx + 2 * marginPx).toDp() }
    val heightDp = with(density) { (rows * cellPx + 2 * marginPx + cellPx * BoardRenderer.SHADOW_FRACTION).toDp() }

    // The hint pulse only runs while a hint is shown; otherwise the board stays still and never redraws.
    val hintPulse: State<Float>? = if (animator.hint != null) {
        rememberInfiniteTransition(label = "hint").animateFloat(
            0f, 1f, infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Reverse), label = "hintPulse",
        )
    } else {
        null
    }

    val enabled by rememberUpdatedState(inputEnabled)
    val swap by rememberUpdatedState(onSwap)
    val interact by rememberUpdatedState(onInteract)
    val armed by rememberUpdatedState(hammerArmed)
    val hammer by rememberUpdatedState(onHammer)

    Canvas(
        modifier = modifier
            .size(widthDp, heightDp)
            .semantics { contentDescription = "Game board, $rows by $cols" }
            .pointerInput(rows, cols, cellPx) {
                val threshold = cellPx / 3f
                fun posAt(x: Float, y: Float): Pos? {
                    val c = ((x - marginPx) / cellPx).toInt().takeIf { x >= marginPx } ?: return null
                    val r = ((y - marginPx) / cellPx).toInt().takeIf { y >= marginPx } ?: return null
                    return if (r in 0 until rows && c in 0 until cols) Pos(r, c) else null
                }
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    interact()
                    if (!enabled) return@awaitEachGesture
                    val start = posAt(down.position.x, down.position.y)
                    var fired = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        val dx = change.position.x - down.position.x
                        val dy = change.position.y - down.position.y
                        if (!fired && start != null && !armed && maxOf(abs(dx), abs(dy)) >= threshold) {
                            fired = true
                            val target = if (abs(dx) >= abs(dy)) Pos(start.row, start.col + if (dx > 0) 1 else -1)
                            else Pos(start.row + if (dy > 0) 1 else -1, start.col)
                            change.consume()
                            if (target.row in 0 until rows && target.col in 0 until cols) {
                                animator.selected = null
                                swap(start, target)
                            }
                        }
                        if (event.type == PointerEventType.Release || !change.pressed) {
                            if (!fired && start != null) {
                                if (armed) hammer(start) else handleTap(animator, animator.base, start, swap)
                            }
                            break
                        }
                    }
                }
            },
    ) {
        renderer.draw(
            this, cellPx, animator.base, animator.step, animator.progress.value,
            animator.hint, hintPulse?.value ?: 0f, animator.selected, animator.sparklesOn,
        )
    }
}

private fun handleTap(animator: BoardAnimator, board: Board, p: Pos, swap: (Pos, Pos) -> Unit) {
    val c = board[p]
    val movable = c is Cell.Gem || c is Cell.ColourBomb
    val sel = animator.selected
    when {
        !movable -> animator.selected = null
        sel == null -> animator.selected = p
        sel == p -> animator.selected = null
        sel.isAdjacent(p) -> { animator.selected = null; swap(sel, p) }
        else -> animator.selected = p
    }
}
