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
            .padding(horizontal = 10.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CartoonIcon(icon, 18.dp)
            androidx.compose.foundation.layout.Spacer(Modifier.size(6.dp))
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

private val glyphPaths: Map<CartoonGlyph, androidx.compose.ui.graphics.Path> = mapOf(
    CartoonGlyph.Play to androidx.compose.ui.graphics.Path().apply {
        moveTo(-0.5f, -0.72f); lineTo(0.78f, 0f); lineTo(-0.5f, 0.72f); close()
    },
    CartoonGlyph.Grid to androidx.compose.ui.graphics.Path().apply {
        val s = 0.4f
        val gap = 0.24f
        for (r in -1..1) for (c in -1..1) {
            val cx = c * (s + gap)
            val cy = r * (s + gap)
            addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    cx - s / 2, cy - s / 2, cx + s / 2, cy + s / 2, androidx.compose.ui.geometry.CornerRadius(0.1f),
                ),
            )
        }
    },
    CartoonGlyph.Next to androidx.compose.ui.graphics.Path().apply {
        moveTo(-0.8f, -0.2f); lineTo(0.1f, -0.2f); lineTo(0.1f, -0.62f); lineTo(0.82f, 0f)
        lineTo(0.1f, 0.62f); lineTo(0.1f, 0.2f); lineTo(-0.8f, 0.2f); close()
    },
    CartoonGlyph.Back to androidx.compose.ui.graphics.Path().apply {
        moveTo(0.8f, -0.2f); lineTo(-0.1f, -0.2f); lineTo(-0.1f, -0.62f); lineTo(-0.82f, 0f)
        lineTo(-0.1f, 0.62f); lineTo(-0.1f, 0.2f); lineTo(0.8f, 0.2f); close()
    },
    // circular arrow: a thick ring from -30 to 240 degrees with an arrowhead at the -30 degree end
    CartoonGlyph.Replay to androidx.compose.ui.graphics.Path().apply {
        val rad = Math.PI / 180.0
        fun pt(angle: Double, r: Double) = Offset((kotlin.math.cos(angle * rad) * r).toFloat(), (kotlin.math.sin(angle * rad) * r).toFloat())
        var first = true
        var a = -30.0
        while (a <= 240.0) {
            val p = pt(a, 0.82)
            if (first) { moveTo(p.x, p.y); first = false } else lineTo(p.x, p.y)
            a += 10.0
        }
        a = 240.0
        while (a >= -30.0) {
            val p = pt(a, 0.5)
            lineTo(p.x, p.y)
            a -= 10.0
        }
        close()
        val mid = pt(-30.0, 0.66)
        val u = pt(-30.0, 1.0)
        val tangent = Offset(-u.y * -1f, u.x * -1f) // direction of decreasing angle
        val inner = Offset(mid.x - u.x * 0.4f, mid.y - u.y * 0.4f)
        val outer = Offset(mid.x + u.x * 0.4f, mid.y + u.y * 0.4f)
        moveTo(inner.x, inner.y)
        lineTo(mid.x + tangent.x * 0.62f, mid.y + tangent.y * 0.62f)
        lineTo(outer.x, outer.y)
        close()
    },
    // chunky X: a plus sign with equal bars, rotated 45 degrees into diagonal arms
    CartoonGlyph.Cancel to run {
        val w = 0.24f
        val l = 0.78f
        val s = 1f / kotlin.math.sqrt(2f)
        val points = listOf(
            w to l, w to w, l to w, l to -w, w to -w, w to -l,
            -w to -l, -w to -w, -l to -w, -l to w, -w to w, -w to l,
        ).map { (x, y) -> (x - y) * s to (x + y) * s }
        androidx.compose.ui.graphics.Path().apply {
            points.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x, y) else lineTo(x, y) }
            close()
        }
    },
)

// The '?' hook: a thick round-capped curve ending in a stem, with the dot drawn below it.
private val helpHook = androidx.compose.ui.graphics.Path().apply {
    moveTo(-0.48f, -0.4f)
    cubicTo(-0.55f, -1f, 0.52f, -1.05f, 0.5f, -0.42f)
    cubicTo(0.48f, -0.05f, 0f, -0.08f, 0f, 0.22f)
}

/**
 * A glyph in the cartoon style used on every button: white silhouette with the same hard
 * [GemColors.FrameOutline] offset shadow as the button labels.
 */
@Composable
fun CartoonIcon(glyph: CartoonGlyph, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension / 2f * 0.82f
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f

        fun silhouette(dx: Float, dy: Float, color: Color) {
            withTransform({
                translate(cx + dx, cy + dy)
                scale(r, r, pivot = Offset.Zero)
            }) {
                if (glyph == CartoonGlyph.Help) {
                    drawPath(
                        helpHook, color,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = 0.22f, cap = androidx.compose.ui.graphics.StrokeCap.Round,
                            join = androidx.compose.ui.graphics.StrokeJoin.Round,
                        ),
                    )
                    drawCircle(color, radius = 0.15f, center = Offset(0f, 0.78f))
                } else {
                    val path = glyphPaths.getValue(glyph)
                    drawPath(path, color, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.12f, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                    drawPath(path, color)
                }
            }
        }
        // Same hard (2px, 3px) outline shadow as the label text.
        silhouette(2f, 3f, GemColors.FrameOutline)
        silhouette(0f, 0f, Color.White)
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
