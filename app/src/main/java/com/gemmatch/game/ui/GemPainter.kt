package com.gemmatch.game.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.gemmatch.game.model.Cell
import com.gemmatch.game.model.GemType
import com.gemmatch.game.model.Special
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Draws pieces. Placeholder shapes are unit paths in [-1,1] built once, so the draw loop only
 * transforms and fills (no allocations). Every gem type has its own colour AND shape.
 */
class GemPainter(private val art: GemArt) {
    private val fills = longArrayOf(
        0xFFE8445A, 0xFF2FBF71, 0xFF3B82F6, 0xFFF5D031, 0xFF9B5DE5, 0xFFF28C28, 0xFFFF8FC7, 0xFF22D3D3,
    ).map { Color(it) }
    private val outlines = fills.map { Color(it.red * 0.38f, it.green * 0.38f, it.blue * 0.42f, 1f) }
    private val lights = fills.map { lerp(it, Color.White, 0.45f) }
    private val brushes = fills.indices.map {
        Brush.verticalGradient(listOf(lights[it], fills[it], lerp(fills[it], Color.Black, 0.22f)), startY = -1f, endY = 1f)
    }
    private val shapes: List<Path> = GemType.entries.map { shapeFor(it) }
    private val outlineStroke = Stroke(width = 0.2f, join = StrokeJoin.Round, cap = StrokeCap.Round)

    /** Sparkle position per shape, in unit coords, chosen to stay inside each outline. */
    private val glossX = floatArrayOf(-0.32f, -0.36f, -0.2f, -0.2f, -0.3f, -0.4f, -0.36f, -0.2f)
    private val glossY = floatArrayOf(-0.4f, -0.4f, 0.12f, -0.18f, -0.3f, -0.12f, -0.2f, -0.34f)

    private val rockFill = Color(0xFF8D96A8)
    private val rockOutline = Color(0xFF3F4658)
    private val rockPath = polygon(floatArrayOf(-0.85f, -0.2f, -0.45f, -0.8f, 0.3f, -0.9f, 0.85f, -0.35f, 0.9f, 0.4f, 0.4f, 0.88f, -0.4f, 0.85f, -0.9f, 0.35f))
    private val crackPath = Path().apply {
        moveTo(-0.1f, -0.85f); lineTo(0.1f, -0.35f); lineTo(-0.2f, 0f); lineTo(0.15f, 0.45f); lineTo(0f, 0.85f)
    }
    private val crackPath2 = Path().apply {
        moveTo(0.1f, -0.35f); lineTo(0.6f, -0.1f); moveTo(-0.2f, 0f); lineTo(-0.65f, 0.1f)
    }
    private val arrowPath = Path().apply {
        addRect(Rect(-0.42f, -0.07f, 0.42f, 0.07f))
        moveTo(-0.8f, 0f); lineTo(-0.4f, -0.3f); lineTo(-0.4f, 0.3f); close()
        moveTo(0.8f, 0f); lineTo(0.4f, -0.3f); lineTo(0.4f, 0.3f); close()
    }
    private val starPath = Path().apply {
        moveTo(0f, -1f); lineTo(0.22f, -0.22f); lineTo(1f, 0f); lineTo(0.22f, 0.22f)
        lineTo(0f, 1f); lineTo(-0.22f, 0.22f); lineTo(-1f, 0f); lineTo(-0.22f, -0.22f); close()
    }
    private val ringColors = listOf(0xFFE8445A, 0xFFF28C28, 0xFFF5D031, 0xFF2FBF71, 0xFF3B82F6, 0xFF9B5DE5).map { Color(it) }
    private val white = Color.White
    private val lineGlow = Color(0xFFFFD54F)

    /** 0..1 breathing value for line-gem overlays, set by the renderer each frame. */
    var linePulse = 0f
    private val whiteSoft = Color(0xAAFFFFFF)
    private val bombCore = Color(0xFF2B2D42)

    fun fillOf(t: GemType) = fills[t.ordinal]

    /** Draws any piece centred at ([cx],[cy]) in a cell of [cell] px. */
    fun drawPiece(s: DrawScope, c: Cell, cx: Float, cy: Float, cell: Float, scale: Float = 1f, alpha: Float = 1f) {
        when (c) {
            is Cell.Gem -> drawGem(s, c.type, c.special, cx, cy, cell, scale, alpha)
            Cell.ColourBomb -> drawBomb(s, cx, cy, cell, scale, alpha)
            is Cell.Rock -> drawRock(s, c.hp, cx, cy, cell, scale, alpha)
            else -> {}
        }
    }

    fun drawGem(s: DrawScope, t: GemType, sp: Special, cx: Float, cy: Float, cell: Float, scale: Float, alpha: Float) {
        val size = cell * (1f - 2 * CELL_PADDING) * scale
        val bmp = art.gems[t.ordinal]
        if (bmp != null) {
            image(s, bmp, cx, cy, size, alpha)
        } else with(s) {
            val r = size / 2f
            translate(cx, cy) {
                scale(r, r, pivot = Offset.Zero) {
                    val i = t.ordinal
                    val p = shapes[i]
                    // bold rounded outline, gradient body, inset bevel facet and one sparkle
                    drawPath(p, outlines[i], alpha = alpha, style = outlineStroke)
                    drawPath(p, brushes[i], alpha = alpha)
                    translate(-0.03f, -0.05f) {
                        scale(0.6f, 0.6f, pivot = Offset.Zero) { drawPath(p, lights[i], alpha = 0.3f * alpha) }
                    }
                    translate(glossX[i], glossY[i]) {
                        scale(0.13f, 0.13f, pivot = Offset.Zero) { drawPath(starPath, white, alpha = alpha) }
                    }
                }
            }
        }
        if (sp != Special.NONE) drawLineOverlay(s, sp, cx, cy, size, alpha)
    }

    private fun drawLineOverlay(s: DrawScope, sp: Special, cx: Float, cy: Float, size: Float, alpha: Float) {
        if (sp == Special.TNT) { drawTnt(s, cx, cy, size, alpha); return }
        val bmp = if (sp == Special.LINE_H) art.overlayLineH else art.overlayLineV
        if (bmp != null) { image(s, bmp, cx, cy, size, alpha); return }
        with(s) {
            val r = size / 2f
            translate(cx, cy) {
                scale(r, r, pivot = Offset.Zero) {
                    if (sp == Special.LINE_V) rotate(90f, Offset.Zero) { overlayArrow(alpha) } else overlayArrow(alpha)
                }
            }
        }
    }

    /** A stick of dynamite drawn over the gem, so the gem's colour still shows around it. */
    private fun drawTnt(s: DrawScope, cx: Float, cy: Float, size: Float, alpha: Float) {
        val bmp = art.tnt
        if (bmp != null) { image(s, bmp, cx, cy, size * 1.0f, alpha); return }
        with(s) {
            val r = size / 2f
            rotate(25f, Offset(cx, cy)) {
                val w = r * 0.7f
                val h = r * 1.3f
                drawRoundRect(Color(0xFF0D1B3E).copy(alpha = alpha), Offset(cx - w / 2 - 3f, cy - h / 2 - 3f), Size(w + 6f, h + 6f), androidx.compose.ui.geometry.CornerRadius(w * 0.25f))
                drawRoundRect(Color(0xFFD83A3A).copy(alpha = alpha), Offset(cx - w / 2, cy - h / 2), Size(w, h), androidx.compose.ui.geometry.CornerRadius(w * 0.22f))
                drawRect(Color(0xFFF2D9A0).copy(alpha = alpha), Offset(cx - w / 2, cy - h * 0.14f), Size(w, h * 0.28f))
            }
        }
    }

    /** Energy bar through the gem with chevrons pointing along its line; the glow breathes with [linePulse]. */
    private fun DrawScope.overlayArrow(alpha: Float) {
        val p = linePulse
        val dark = Color(0xFF1C2433)
        drawRoundRect(lineGlow.copy(alpha = (0.3f + 0.25f * p) * alpha), Offset(-0.9f, -0.2f - 0.04f * p), Size(1.8f, 0.4f + 0.08f * p), CornerRadius(0.25f))
        drawRoundRect(dark.copy(alpha = 0.6f * alpha), Offset(-0.76f, -0.11f), Size(1.52f, 0.22f), CornerRadius(0.11f))
        drawRoundRect(white.copy(alpha = alpha), Offset(-0.73f, -0.07f), Size(1.46f, 0.14f), CornerRadius(0.07f))
        val shift = 0.07f * p
        for (side in intArrayOf(-1, 1)) {
            val chevron = Path().apply {
                moveTo(side * (0.34f + shift), -0.27f); lineTo(side * (0.64f + shift), 0f); lineTo(side * (0.34f + shift), 0.27f)
            }
            drawPath(chevron, dark.copy(alpha = 0.7f * alpha), style = Stroke(0.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(chevron, white.copy(alpha = alpha), style = Stroke(0.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawCircle(dark.copy(alpha = 0.7f * alpha), 0.13f + 0.03f * p, Offset(side * 0.82f, 0f))
            drawCircle(lineGlow.copy(alpha = alpha), 0.09f + 0.03f * p, Offset(side * 0.82f, 0f))
        }
    }

    fun drawBomb(s: DrawScope, cx: Float, cy: Float, cell: Float, scale: Float, alpha: Float) {
        val size = cell * (1f - 2 * CELL_PADDING) * scale
        val bmp = art.overlayColourBomb
        if (bmp != null) { image(s, bmp, cx, cy, size, alpha); return }
        with(s) {
            val r = size / 2f
            drawCircle(bombCore.copy(alpha = alpha), radius = r * 0.92f, center = Offset(cx, cy))
            val ringR = r * 0.7f
            for (i in ringColors.indices) {
                drawArc(
                    ringColors[i].copy(alpha = alpha), startAngle = i * 60f, sweepAngle = 56f, useCenter = false,
                    topLeft = Offset(cx - ringR, cy - ringR), size = Size(ringR * 2, ringR * 2),
                    style = Stroke(width = r * 0.22f, cap = StrokeCap.Butt),
                )
            }
            translate(cx - r * 0.25f, cy - r * 0.3f) { scale(r * 0.18f, r * 0.18f, pivot = Offset.Zero) { drawPath(starPath, white.copy(alpha = alpha)) } }
        }
    }

    fun drawRock(s: DrawScope, hp: Int, cx: Float, cy: Float, cell: Float, scale: Float, alpha: Float, broken: Boolean = false) {
        val size = cell * (1f - 2 * CELL_PADDING) * scale
        val bmp = when {
            broken -> art.rockBroken ?: art.rockCracked
            hp >= 2 -> art.rockFull
            else -> art.rockCracked ?: art.rockFull
        }
        if (bmp != null) { image(s, bmp, cx, cy, size, alpha); return }
        with(s) {
            val r = size / 2f
            translate(cx, cy) {
                scale(r, r, pivot = Offset.Zero) {
                    drawPath(rockPath, rockFill.copy(alpha = alpha))
                    drawPath(rockPath, rockOutline.copy(alpha = alpha), style = Stroke(width = 0.12f))
                    val crackStyle = Stroke(width = 0.08f, cap = StrokeCap.Round)
                    if (hp <= 2 || broken) drawPath(crackPath, rockOutline.copy(alpha = alpha), style = crackStyle)
                    if (hp <= 1 || broken) drawPath(crackPath2, rockOutline.copy(alpha = alpha), style = crackStyle)
                }
            }
        }
    }

    /** One sparkle frame; [t] runs 0..1 over the burst. */
    fun drawSparkle(s: DrawScope, cx: Float, cy: Float, cell: Float, t: Float) {
        val frame = (t * 4.99f).toInt().coerceIn(0, 4)
        val bmp = art.sparkles[frame]
        val size = cell * (0.5f + 0.7f * t)
        if (bmp != null) { image(s, bmp, cx, cy, size, 1f - t * 0.6f); return }
        with(s) {
            val r = size / 2f
            val a = (1f - t).coerceIn(0f, 1f)
            translate(cx, cy) {
                scale(r, r, pivot = Offset.Zero) {
                    drawPath(starPath, white.copy(alpha = a))
                    rotate(45f, Offset.Zero) { scale(0.6f, 0.6f, pivot = Offset.Zero) { drawPath(starPath, white.copy(alpha = a)) } }
                }
            }
        }
    }

    fun drawStarShape(s: DrawScope, cx: Float, cy: Float, radius: Float, color: Color) {
        with(s) {
            translate(cx, cy) { scale(radius, radius, pivot = Offset.Zero) { drawPath(fivePointStar, color) } }
        }
    }

    private val fivePointStar = Path().apply {
        for (i in 0 until 10) {
            val a = -PI / 2 + i * PI / 5
            val rad = if (i % 2 == 0) 1f else 0.45f
            val x = (cos(a) * rad).toFloat()
            val y = (sin(a) * rad).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    private fun image(s: DrawScope, bmp: ImageBitmap, cx: Float, cy: Float, size: Float, alpha: Float) {
        val px = size.toInt().coerceAtLeast(1)
        s.drawImage(
            bmp, srcOffset = IntOffset.Zero, srcSize = IntSize(bmp.width, bmp.height),
            dstOffset = IntOffset((cx - px / 2f).toInt(), (cy - px / 2f).toInt()), dstSize = IntSize(px, px),
            alpha = alpha, filterQuality = FilterQuality.Medium,
        )
    }

    private fun shapeFor(t: GemType): Path = Path().apply {
        when (t) {
            GemType.RUBY -> addOval(Rect(-0.84f, -0.84f, 0.84f, 0.84f))
            GemType.EMERALD -> addRoundRect(RoundRect(Rect(-0.74f, -0.74f, 0.74f, 0.74f), CornerRadius(0.2f)))
            GemType.SAPPHIRE -> addPolygon(floatArrayOf(0f, -0.88f, 0.88f, 0.62f, -0.88f, 0.62f))
            GemType.CITRINE -> addPolygon(FloatArray(20) { i ->
                val a = -PI / 2 + (i / 2) * (PI / 5)
                val rad = if ((i / 2) % 2 == 0) 0.92f else 0.42f
                (if (i % 2 == 0) cos(a) else sin(a)).toFloat() * rad
            })
            GemType.AMETHYST -> addPolygon(FloatArray(10) { i ->
                val a = -PI / 2 + (i / 2) * (2 * PI / 5)
                (if (i % 2 == 0) cos(a) else sin(a)).toFloat() * 0.9f + (if (i % 2 == 1) 0.06f else 0f)
            })
            GemType.OPAL -> addPolygon(floatArrayOf(
                -0.28f, -0.86f, 0.28f, -0.86f, 0.28f, -0.28f, 0.86f, -0.28f, 0.86f, 0.28f, 0.28f, 0.28f,
                0.28f, 0.86f, -0.28f, 0.86f, -0.28f, 0.28f, -0.86f, 0.28f, -0.86f, -0.28f, -0.28f, -0.28f,
            ))
            GemType.QUARTZ -> {
                moveTo(0f, 0.8f)
                cubicTo(-1.05f, 0.05f, -0.65f, -0.8f, 0f, -0.36f)
                cubicTo(0.65f, -0.8f, 1.05f, 0.05f, 0f, 0.8f)
                close()
            }
            GemType.TURQUOISE -> addPolygon(floatArrayOf(0f, -0.88f, 0.68f, 0f, 0f, 0.88f, -0.68f, 0f))
        }
    }

    private fun Path.addPolygon(p: FloatArray) {
        moveTo(p[0], p[1])
        var i = 2
        while (i < p.size) { lineTo(p[i], p[i + 1]); i += 2 }
        close()
    }

    private fun polygon(p: FloatArray) = Path().apply { addPolygon(p) }
}
