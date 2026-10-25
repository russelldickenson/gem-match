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

@Composable
fun GemButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    description: String = text,
) {
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 56.dp, minWidth = 56.dp)
            .cartoon(
                corner = 20.dp, border = 3.dp, shadow = 4.dp,
                top = if (primary) GemColors.BtnTop else GemColors.BtnAltTop,
                bottom = if (primary) GemColors.BtnBottom else GemColors.BtnAltBottom,
            )
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text, color = Color.White,
            style = androidx.compose.material3.MaterialTheme.typography.labelLarge.copy(
                fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                shadow = androidx.compose.ui.graphics.Shadow(GemColors.FrameOutline, Offset(2f, 3f), 0f),
            ),
            textAlign = TextAlign.Center,
        )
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
fun CartoonText(text: String, fontSize: androidx.compose.ui.unit.TextUnit, modifier: Modifier = Modifier) {
    val base = androidx.compose.ui.text.TextStyle(fontSize = fontSize, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, textAlign = TextAlign.Center)
    val outline = Stroke(width = fontSize.value * 0.3f, join = androidx.compose.ui.graphics.StrokeJoin.Round)
    Box(modifier, contentAlignment = Alignment.Center) {
        Text(text, Modifier.offset(y = (fontSize.value * 0.06f).dp).clearAndSetSemantics {}, style = base.copy(color = GemColors.FrameShadow, drawStyle = outline))
        Text(text, Modifier.clearAndSetSemantics {}, style = base.copy(color = GemColors.FrameOutline, drawStyle = outline))
        Text(text, style = base.copy(brush = cartoonTextBrush))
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

enum class CartoonGlyph { Play, Grid }

private val glyphBrush = androidx.compose.ui.graphics.Brush.verticalGradient(listOf(GemColors.FrameTop, GemColors.FrameBottom), startY = -1f, endY = 1f)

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
)

/** A glyph in the cartoon style: gradient fill, thick navy outline, hard drop shadow. */
@Composable
fun CartoonIcon(glyph: CartoonGlyph, size: Dp, modifier: Modifier = Modifier, flatColor: Color? = null) {
    val path = glyphPaths.getValue(glyph)
    val outline = Stroke(width = 0.2f, join = androidx.compose.ui.graphics.StrokeJoin.Round)
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension / 2f * 0.82f
        translate(this.size.width / 2f, this.size.height / 2f) {
            scale(r, r, pivot = Offset.Zero) {
                if (flatColor != null) {
                    // quiet version: a single-colour glyph with softly rounded corners, no outline or shadow
                    drawPath(path, flatColor, style = Stroke(width = 0.12f, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                    drawPath(path, flatColor)
                    return@scale
                }
                translate(0f, 0.09f) {
                    drawPath(path, GemColors.FrameShadow, style = outline)
                    drawPath(path, GemColors.FrameShadow)
                }
                drawPath(path, GemColors.FrameOutline, style = outline)
                drawPath(path, glyphBrush)
            }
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
