package com.gemmatch.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.getValue
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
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

/** Palette for an arcade key: gradient face, darker extruded side wall, outline and label/icon tint. */
internal class KeyPalette(
    val top: Color, val bottom: Color, val wall: Color, val label: Color, val outline: Color,
)

internal val GoldKey = KeyPalette(
    top = Color(0xFFFFD45C), bottom = Color(0xFFFF9A2A), wall = Color(0xFFC96912),
    label = GemColors.FrameOutline, outline = GemColors.FrameOutline,
)
internal val MintKey = KeyPalette(
    top = GemColors.BtnTop, bottom = GemColors.BtnBottom, wall = Color(0xFF1A8A72),
    label = GemColors.FrameOutline, outline = GemColors.FrameOutline,
)
internal val NavyKey = KeyPalette(
    top = Color(0xFF2A467E), bottom = Color(0xFF1B2F5E), wall = Color(0xFF121F3F),
    label = Color.White, outline = GemColors.FrameOutline,
)
internal val ActiveNavyKey = KeyPalette(
    top = Color(0xFF2A467E), bottom = Color(0xFF1B2F5E), wall = Color(0xFF121F3F),
    label = Color.White, outline = GemColors.Accent,
)

/**
 * Draws a chunky arcade key: a gradient face over a darker extruded side wall inside a 2dp outline,
 * with a hard-edged diagonal sheen. [press] returns 0..1 and sinks the face onto the wall.
 */
internal fun Modifier.arcadeKey(
    colors: KeyPalette, wall: Dp, press: () -> Float, corner: Dp = 16.dp, sheen: Boolean = false,
): Modifier = this.drawBehind {
    val w = size.width
    val h = size.height
    val wallPx = wall.toPx()
    val faceH = h - wallPx
    val p = press().coerceIn(0f, 1f)
    val wallNow = wallPx + (2.dp.toPx() - wallPx) * p
    val faceTop = wallPx - wallNow
    val r = CornerRadius(corner.toPx())
    // extruded body behind the face
    drawRoundRect(colors.wall, Offset(0f, faceTop), androidx.compose.ui.geometry.Size(w, h - faceTop), r)
    // face
    drawRoundRect(
        Brush.verticalGradient(listOf(colors.top, colors.bottom), startY = faceTop, endY = faceTop + faceH),
        Offset(0f, faceTop), androidx.compose.ui.geometry.Size(w, faceH), r,
    )
    // hard-edged diagonal sheen across the left third, clipped to the face
    val facePath = Path().apply { addRoundRect(RoundRect(Rect(0f, faceTop, w, faceTop + faceH), r)) }
    clipPath(facePath) {
        val band = Path().apply {
            moveTo(-w * 0.04f, faceTop); lineTo(w * 0.26f, faceTop)
            lineTo(w * 0.10f, faceTop + faceH); lineTo(-w * 0.04f, faceTop + faceH); close()
        }
        val alpha = if (sheen) 0.30f else if (colors.label == Color.White) 0.08f else 0.20f
        drawPath(band, Color.White.copy(alpha = alpha))
    }
    // top edge highlight
    drawRoundRect(
        Color.White.copy(alpha = 0.25f), Offset(10.dp.toPx(), faceTop + 3.dp.toPx()),
        androidx.compose.ui.geometry.Size(w - 20.dp.toPx(), 2.dp.toPx()), CornerRadius(1.dp.toPx()),
    )
    // key outline
    drawRoundRect(colors.outline, Offset.Zero, androidx.compose.ui.geometry.Size(w, h), r, style = Stroke(2.dp.toPx()))
}

/** Moves a key's content down with the face while pressed, matching [arcadeKey]'s sinking face. */
internal fun Modifier.keyPressOffset(press: () -> Float, wall: Dp): Modifier = this.graphicsLayer {
    translationY = press().coerceIn(0f, 1f) * (wall.toPx() - 2.dp.toPx())
}

/** Small flat chevron cue on navigational keys. */
@Composable
internal fun KeyChevron(tint: Color, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val p = Path().apply {
            moveTo(w * 0.34f, h * 0.18f); lineTo(w * 0.68f, h * 0.5f); lineTo(w * 0.34f, h * 0.82f)
        }
        drawPath(p, tint, style = Stroke(w * 0.16f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/**
 * Arcade-key button for support actions. One height everywhere: 56dp total (51dp face + 5dp wall),
 * flat leading glyph plus label. Prominent, stacked actions use the larger label role; paired actions
 * split a row evenly with weight(1f). The face sinks onto the wall when pressed.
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
    chevron: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press = animateFloatAsState(if (pressed) 1f else 0f, tween(70), label = "keyPress")
    val colors = if (primary) MintKey else NavyKey
    val wall = 5.dp
    val hpad = if (prominent) 12.dp else 10.dp
    Row(
        modifier = modifier
            .height(56.dp)
            .arcadeKey(colors, wall, { press.value }, sheen = sheen)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .keyPressOffset({ press.value }, wall)
            .padding(start = hpad, end = hpad, bottom = wall),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        CartoonIcon(icon, if (prominent) 24.dp else 20.dp, tint = colors.label)
        androidx.compose.foundation.layout.Spacer(Modifier.size(if (prominent) 8.dp else 6.dp))
        Text(
            text, color = colors.label,
            style = if (prominent) androidx.compose.material3.MaterialTheme.typography.labelLarge
            else androidx.compose.material3.MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center, maxLines = 1, softWrap = false,
        )
        if (chevron) {
            androidx.compose.foundation.layout.Spacer(Modifier.size(6.dp))
            KeyChevron(colors.label, if (prominent) 18.dp else 16.dp)
        }
    }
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
 * A flat glyph drawn in a single [tint], sized to sit on an arcade key over solid faces and
 * dark navy keys alike. Strokes stay rounded so it keeps the chunky cartoon feel.
 */
@Composable
fun CartoonIcon(glyph: CartoonGlyph, size: Dp, modifier: Modifier = Modifier, tint: Color = Color.White) {
    Canvas(modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = this.size.minDimension / 2f * 0.86f
        if (glyph == CartoonGlyph.Help || glyph == CartoonGlyph.Replay) {
            withTransform({
                translate(cx, cy)
                scale(r, r, pivot = Offset.Zero)
            }) {
                val style = Stroke(
                    width = if (glyph == CartoonGlyph.Help) 0.28f else 0.26f,
                    cap = StrokeCap.Round, join = StrokeJoin.Round,
                )
                if (glyph == CartoonGlyph.Help) {
                    drawPath(helpHook, tint, style = style)
                    drawCircle(tint, radius = 0.19f, center = Offset(0f, 0.80f))
                } else {
                    drawArc(tint, -45f, 300f, false, Offset(-0.62f, -0.62f), androidx.compose.ui.geometry.Size(1.24f, 1.24f), style = style)
                    drawPath(replayHead, tint)
                    drawPath(replayHead, tint, style = Stroke(0.06f, join = StrokeJoin.Round))
                }
            }
        } else {
            val k = this.size.minDimension * 0.86f / 256f
            withTransform({
                translate(cx, cy)
                scale(k, k, pivot = Offset.Zero)
                translate(-128f, -128f)
            }) { drawPath(glyphPaths.getValue(glyph), tint) }
        }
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
