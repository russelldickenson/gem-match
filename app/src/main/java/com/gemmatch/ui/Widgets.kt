package com.gemmatch.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.getValue
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocal
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gemmatch.game.ui.GemPainter
import com.gemmatch.ui.theme.GemColors
import kotlinx.coroutines.delay

val LocalGemPainter = compositionLocalOf<GemPainter> { error("GemPainter not provided") }

/**
 * Cartoon button for support actions. One height everywhere: 56dp tall, leading glyph plus label.
 * Prominent, stacked actions use the larger label role; paired actions split a row evenly with weight(1f).
 * It sinks slightly when pressed, and with [sheen] a soft diagonal light crosses the plate.
 */
@Composable
fun GemButton(
    text: String,
    onClick: () -> Unit,
    icon: CartoonGlyph,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    description: String = text,
    sheen: Boolean = false,
    prominent: Boolean = false,
) {
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by androidx.compose.animation.core.animateFloatAsState(if (pressed) 0.96f else 1f, label = "press")
    val iconSize = if (prominent) 40.dp else 24.dp
    val gap = if (prominent) 8.dp else 6.dp
    val hpad = if (prominent) 12.dp else 10.dp
    val vpad = if (prominent) 8.dp else 12.dp
    Box(
        modifier = modifier
            .graphicsLayer { scaleX = press; scaleY = press }
            .defaultMinSize(minHeight = 56.dp, minWidth = 56.dp)
            .cartoon(
                corner = 20.dp, border = 3.dp, shadow = 4.dp,
                top = if (primary) GemColors.BtnTop else GemColors.BtnAltTop,
                bottom = if (primary) GemColors.BtnBottom else GemColors.BtnAltBottom,
            )
            .then(if (sheen) Modifier.drawBehind { drawSheen() } else Modifier)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(horizontal = hpad, vertical = vpad),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CartoonIcon(icon, iconSize)
            androidx.compose.foundation.layout.Spacer(Modifier.size(gap))
            Text(
                text, color = Color.White,
                style = (if (prominent) androidx.compose.material3.MaterialTheme.typography.labelLarge
                    else androidx.compose.material3.MaterialTheme.typography.labelMedium)
                    .copy(shadow = androidx.compose.ui.graphics.Shadow(GemColors.FrameOutline, Offset(2f, 3f), 0f)),
                textAlign = TextAlign.Center, maxLines = 1, softWrap = false,
            )
        }
    }
}

/** A soft diagonal band of light across the left of the plate, inside its border. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSheen() {
    val inset = 3.dp.toPx()
    val w = size.width
    val h = size.height
    drawRoundRect(
        brush = androidx.compose.ui.graphics.Brush.linearGradient(
            0f to Color.Transparent, 0.35f to Color.White.copy(alpha = 0.22f), 0.7f to Color.Transparent,
            start = Offset(0f, h), end = Offset(w * 0.75f, 0f),
        ),
        topLeft = Offset(inset, inset),
        size = androidx.compose.ui.geometry.Size(w - 2 * inset, h - 2 * inset),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(17.dp.toPx()),
    )
}

/** Fades and slides a control up into place after [delayMs]; does nothing when [enabled] is false. */
@Composable
fun Modifier.entrance(delayMs: Int, enabled: Boolean = true): Modifier {
    val progress = remember { Animatable(if (enabled) 0f else 1f) }
    LaunchedEffect(enabled) {
        if (enabled) {
            delay(delayMs.toLong())
            progress.animateTo(1f, androidx.compose.animation.core.tween(280))
        } else progress.snapTo(1f)
    }
    return this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 14.dp.toPx()
    }
}

/** Three stars; the first [earned] are lit. With [animate] each lit star pops in one after another. */
@Composable
fun StarsRow(earned: Int, size: Dp, animate: Boolean = false, modifier: Modifier = Modifier) {
    val painter = LocalGemPainter.current
    Row(modifier.semantics { contentDescription = "$earned of 3 stars" }) {
        for (i in 0 until 3) {
            val s = remember { Animatable(if (animate) 0f else 1f) }
            LaunchedEffect(animate) {
                if (animate && i < earned) {
                    delay(250L * (i + 1))
                    s.animateTo(1.25f, androidx.compose.animation.core.tween(160))
                    s.animateTo(1f, androidx.compose.animation.core.tween(120))
                }
            }
            val lit = i < earned
            Canvas(Modifier.size(size).padding(1.dp).graphicsLayer {
                val k = if (lit) s.value else 1f
                scaleX = k; scaleY = k
            }) {
                val show = !animate || !lit || s.value > 0f
                if (show) painter.drawStarShape(this, this.size.width / 2, this.size.height / 2, this.size.width / 2, if (lit) GemColors.Star else GemColors.StarOff)
            }
        }
    }
}

/** Pause glyph drawn in code (no icon library). */
@Composable
fun PauseButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(52.dp)
            .flatPlate(corner = 16.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Pause" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(22.dp)) {
            val w = size.width * 0.28f
            drawRoundRect(androidx.compose.ui.graphics.Color.White, Offset(size.width * 0.1f, 0f), androidx.compose.ui.geometry.Size(w, size.height), androidx.compose.ui.geometry.CornerRadius(4f))
            drawRoundRect(androidx.compose.ui.graphics.Color.White, Offset(size.width * 0.62f, 0f), androidx.compose.ui.geometry.Size(w, size.height), androidx.compose.ui.geometry.CornerRadius(4f))
        }
    }
}

@Composable
fun CheckMark(modifier: Modifier = Modifier) {
    Canvas(modifier.size(20.dp)) {
        val p = androidx.compose.ui.graphics.Path().apply {
            moveTo(size.width * 0.15f, size.height * 0.55f)
            lineTo(size.width * 0.42f, size.height * 0.8f)
            lineTo(size.width * 0.88f, size.height * 0.22f)
        }
        drawPath(p, GemColors.Accent, style = Stroke(width = 5f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }
}

/**
 * Cartoon plate: hard drop shadow, thick dark outline, bright gradient body and a glossy streak.
 * The shadow is drawn below the bounds, so leave a few dp of space under the element.
 */
fun Modifier.cartoon(
    corner: Dp = 16.dp, border: Dp = 3.dp, shadow: Dp = 3.dp,
    top: Color = GemColors.FrameTop, bottom: Color = GemColors.FrameBottom,
): Modifier = this.drawBehind {
    val r = corner.toPx()
    val b = border.toPx()
    val sh = shadow.toPx()
    val w = size.width
    val h = size.height
    drawRoundRect(GemColors.FrameShadow, Offset(0f, sh), size, androidx.compose.ui.geometry.CornerRadius(r))
    drawRoundRect(GemColors.FrameOutline, Offset.Zero, size, androidx.compose.ui.geometry.CornerRadius(r))
    drawRoundRect(
        androidx.compose.ui.graphics.Brush.verticalGradient(listOf(top, bottom), startY = 0f, endY = h),
        Offset(b, b), androidx.compose.ui.geometry.Size(w - 2 * b, h - 2 * b), androidx.compose.ui.geometry.CornerRadius(r - b),
    )
    drawRoundRect(
        androidx.compose.ui.graphics.Color.White, Offset(r * 0.7f, b * 1.5f),
        androidx.compose.ui.geometry.Size(w - r * 1.4f, b * 0.9f), androidx.compose.ui.geometry.CornerRadius(b), alpha = 0.6f,
    )
}

/** Flat navy plate with a thin lighter outline; quiet supporting UI that leaves the orange for the board. */
fun Modifier.flatPlate(corner: Dp = 16.dp, border: Dp = 2.dp): Modifier = this.drawBehind {
    val r = corner.toPx()
    val b = border.toPx()
    drawRoundRect(GemColors.PlateOutline, Offset.Zero, size, androidx.compose.ui.geometry.CornerRadius(r))
    drawRoundRect(
        GemColors.Panel, Offset(b, b), androidx.compose.ui.geometry.Size(size.width - 2 * b, size.height - 2 * b),
        androidx.compose.ui.geometry.CornerRadius(r - b),
    )
}

private val cartoonTextBrush = androidx.compose.ui.graphics.Brush.verticalGradient(listOf(GemColors.FrameTop, GemColors.FrameBottom))

/** Text in the cartoon style of the grid frame: bright gradient fill, thick dark outline, hard drop shadow. */
@Composable
fun CartoonText(
    text: String, fontSize: androidx.compose.ui.unit.TextUnit, modifier: Modifier = Modifier,
    brush: androidx.compose.ui.graphics.Brush? = null,
) {
    // Start from the display role so the face is Grandstander ExtraBold; line height follows the size.
    val base = androidx.compose.material3.MaterialTheme.typography.displayLarge.copy(
        fontSize = fontSize, lineHeight = fontSize * 1.05f, textAlign = TextAlign.Center,
    )
    val outline = Stroke(width = fontSize.value * 0.3f, join = androidx.compose.ui.graphics.StrokeJoin.Round)
    Box(modifier, contentAlignment = Alignment.Center) {
        Text(text, Modifier.offset(y = (fontSize.value * 0.06f).dp).clearAndSetSemantics {}, style = base.copy(color = GemColors.FrameShadow, drawStyle = outline))
        Text(text, Modifier.clearAndSetSemantics {}, style = base.copy(color = GemColors.FrameOutline, drawStyle = outline))
        Text(text, style = base.copy(brush = brush ?: cartoonTextBrush).copy(color = Color.Unspecified))
    }
}

/** iOS-style switch: pill track that turns green when on, white thumb that slides across. */
@Composable
fun IosToggle(checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val thumbX by androidx.compose.animation.core.animateDpAsState(if (checked) 20.dp else 0.dp, label = "thumb")
    val track by androidx.compose.animation.animateColorAsState(if (checked) GemColors.ToggleOn else GemColors.TrackOff, label = "track")
    Box(
        modifier
            .size(width = 48.dp, height = 28.dp)
            .background(track, RoundedCornerShape(14.dp))
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(2.dp),
    ) {
        Box(
            Modifier
                .offset(x = thumbX)
                .size(24.dp)
                .shadow(2.dp, CircleShape)
                .background(Color.White, CircleShape),
        )
    }
}

enum class CartoonGlyph { Play, Next, Back, Grid, Replay, Cancel, Help }

private fun roundedPolygon(points: List<Pair<Float, Float>>, radius: Float): androidx.compose.ui.graphics.Path =
    androidx.compose.ui.graphics.Path().apply {
        val n = points.size
        for (i in 0 until n) {
            val prev = points[(i + n - 1) % n]
            val cur = points[i]
            val next = points[(i + 1) % n]
            val pdx = prev.first - cur.first
            val pdy = prev.second - cur.second
            val ndx = next.first - cur.first
            val ndy = next.second - cur.second
            val pl = kotlin.math.hypot(pdx, pdy)
            val nl = kotlin.math.hypot(ndx, ndy)
            val r = minOf(radius, pl * 0.45f, nl * 0.45f)
            val sx = cur.first + pdx / pl * r
            val sy = cur.second + pdy / pl * r
            val ex = cur.first + ndx / nl * r
            val ey = cur.second + ndy / nl * r
            if (i == 0) moveTo(sx, sy) else lineTo(sx, sy)
            quadraticTo(cur.first, cur.second, ex, ey)
        }
        close()
    }

// Bespoke chunky glyphs on a 256x256 grid, centred at 128.
private val glyphPaths: Map<CartoonGlyph, androidx.compose.ui.graphics.Path> = mapOf(
    CartoonGlyph.Play to roundedPolygon(
        listOf(78f to 42f, 212f to 128f, 78f to 214f), 28f,
    ),
    CartoonGlyph.Next to roundedPolygon(
        listOf(
            28f to 104f, 136f to 104f, 136f to 48f, 226f to 128f,
            136f to 208f, 136f to 152f, 28f to 152f,
        ), 14f,
    ),
    CartoonGlyph.Back to roundedPolygon(
        listOf(
            228f to 104f, 120f to 104f, 120f to 48f, 30f to 128f,
            120f to 208f, 120f to 152f, 228f to 152f,
        ), 14f,
    ),
    CartoonGlyph.Cancel to roundedPolygon(
        listOf(
            78.2f to 226.7f, 128f to 176.9f, 177.8f to 226.7f, 226.7f to 177.8f,
            176.9f to 128f, 226.7f to 78.2f, 177.8f to 29.3f, 128f to 79.1f,
            78.2f to 29.3f, 29.3f to 78.2f, 79.1f to 128f, 29.3f to 177.8f,
        ), 11f,
    ),
    CartoonGlyph.Grid to androidx.compose.ui.graphics.Path().apply {
        for (row in 0..1) for (col in 0..1) {
            val x = 26f + col * 114f
            val y = 26f + row * 114f
            addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    x, y, x + 90f, y + 90f, androidx.compose.ui.geometry.CornerRadius(26f),
                ),
            )
        }
    },
)

// Thick round-capped question mark in unit coordinates, with a fat dot below.
private val helpHook = androidx.compose.ui.graphics.Path().apply {
    moveTo(-0.44f, -0.42f)
    cubicTo(-0.5f, -1.03f, 0.5f, -1.03f, 0.48f, -0.38f)
    cubicTo(0.46f, -0.02f, 0f, -0.06f, 0f, 0.26f)
}

// Arrowhead for the circular replay arc, in unit coordinates.
private val replayHead = roundedPolygon(
    listOf(0.322f to -0.728f, -0.230f to -0.860f, -0.091f to -0.338f), 0.07f,
)

/**
 * A glyph in the cartoon style used on every button: a glossy white face, dark outline,
 * extruded navy depth and hard offset shadow.
 */
@Composable
fun CartoonIcon(glyph: CartoonGlyph, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension / 2f * 0.86f
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val unit = this.size.minDimension / 18f
        val faceBrush = androidx.compose.ui.graphics.Brush.verticalGradient(
            colors = listOf(Color.White, GemColors.OffWhiteBottom),
            startY = -1f, endY = 1f,
        )

        fun layer(color: Color = Color.Unspecified, brush: androidx.compose.ui.graphics.Brush? = null,
            dx: Float = 0f, dy: Float = 0f, scaleMul: Float = 1f) {
            if (glyph == CartoonGlyph.Help || glyph == CartoonGlyph.Replay) {
                withTransform({
                    translate(cx + dx, cy + dy)
                    scale(r * scaleMul, r * scaleMul, pivot = Offset.Zero)
                }) {
                    val style = Stroke(
                        width = if (glyph == CartoonGlyph.Help) 0.32f else 0.30f,
                        cap = androidx.compose.ui.graphics.StrokeCap.Round,
                        join = androidx.compose.ui.graphics.StrokeJoin.Round,
                    )
                    fun strokeOrFill(path: androidx.compose.ui.graphics.Path, style: androidx.compose.ui.graphics.drawscope.DrawStyle? = null) {
                        val drawStyle = style ?: androidx.compose.ui.graphics.drawscope.Fill
                        if (brush != null) drawPath(path, brush, style = drawStyle)
                        else drawPath(path, color, style = drawStyle)
                    }
                    if (glyph == CartoonGlyph.Help) {
                        strokeOrFill(helpHook, style)
                        if (brush != null) drawCircle(brush, radius = 0.19f, center = Offset(0f, 0.80f))
                        else drawCircle(color, radius = 0.19f, center = Offset(0f, 0.80f))
                    } else {
                        if (brush != null) {
                            drawArc(brush, -45f, 300f, false, Offset(-0.62f, -0.62f), androidx.compose.ui.geometry.Size(1.24f, 1.24f), style = style)
                        } else {
                            drawArc(color, -45f, 300f, false, Offset(-0.62f, -0.62f), androidx.compose.ui.geometry.Size(1.24f, 1.24f), style = style)
                        }
                        strokeOrFill(replayHead)
                    }
                }
            } else {
                withTransform({
                    translate(cx + dx, cy + dy)
                    val k = r * scaleMul / 128f
                    scale(k, k, pivot = Offset.Zero)
                    translate(-128f, -128f)
                }) {
                    val path = glyphPaths.getValue(glyph)
                    if (brush != null) drawPath(path, brush) else drawPath(path, color)
                }
            }
        }

        // Hard drop shadow, then extruded depth below the face.
        layer(GemColors.FrameOutline, dx = unit * 0.55f, dy = unit * 0.80f, scaleMul = 1.11f)
        val depth = r * 0.18f
        val steps = maxOf(2, kotlin.math.ceil(depth / (unit * 0.45f)).toInt())
        for (i in steps downTo 1) {
            layer(GemColors.FrameShadow, dy = depth * i / steps, scaleMul = 1.11f)
        }
        // Dark outline around the face, then the glossy ivory face.
        layer(GemColors.FrameOutline, scaleMul = 1.12f)
        layer(brush = faceBrush)
    }
}

/** Quiet button: flat fill, thin darker border and a soft low shadow (no gradient or gloss). */
fun Modifier.softButton(
    fill: Color, border: Color, corner: Dp = 20.dp, borderWidth: Dp = 2.dp, shadow: Dp = 3.dp,
): Modifier = this.drawBehind {
    val r = corner.toPx()
    val b = borderWidth.toPx()
    drawRoundRect(GemColors.FrameShadow, Offset(0f, shadow.toPx()), size, androidx.compose.ui.geometry.CornerRadius(r), alpha = 0.3f)
    drawRoundRect(border, Offset.Zero, size, androidx.compose.ui.geometry.CornerRadius(r))
    drawRoundRect(
        fill, Offset(b, b), androidx.compose.ui.geometry.Size(size.width - 2 * b, size.height - 2 * b),
        androidx.compose.ui.geometry.CornerRadius(r - b),
    )
}
