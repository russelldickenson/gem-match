package com.gemmatch.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gemmatch.data.Progress
import com.gemmatch.game.model.Level
import com.gemmatch.ui.theme.GemColors
import kotlin.math.sin

internal const val ZONE_SIZE = 10
private val ROW_H = 124.dp
private val CENTER = 52.dp
private val BANNER_H = 56.dp

private class Zone(val tint: Color, val top: Color, val bottom: Color)

private val zones = listOf(
    Zone(Color(0xFF7C5CFF).copy(alpha = 0f), Color(0xFF8B6CF0), Color(0xFF5B3FC4)),
    Zone(Color(0xFF14B8A6).copy(alpha = 0.3f), Color(0xFF2DD4BF), Color(0xFF0F8F82)),
    Zone(Color(0xFFE0457B).copy(alpha = 0.3f), Color(0xFFF2689A), Color(0xFFB92B5E)),
)

private fun nodeX(index: Int) = 0.5f + 0.27f * sin(index * 0.95f)

/** Winding trail of level nodes. Opens scrolled to the next unfinished level; the backdrop tint follows the zone (10 levels each). */
@Composable
fun LevelSelect(levels: List<Level>, progress: Progress, onPick: (Int) -> Unit, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val current = progress.nextUnfinished(levels)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (current - 1).coerceAtLeast(0))
    val zone by remember { derivedStateOf { ((listState.firstVisibleItemIndex + 2).coerceAtMost(levels.lastIndex)) / ZONE_SIZE } }
    val tint by animateColorAsState(zones[zone % zones.size].tint, tween(600), label = "zoneTint")

    BackdropBox(progress.reduceMotion, glowY = 0.08f, tint = tint) {
        Column(Modifier.fillMaxSize()) {
            LevelHeader(levels, progress, onBack)
            LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(bottom = 48.dp)) {
                itemsIndexed(levels) { index, level ->
                    LevelRow(index, levels, progress, current, progress.reduceMotion, onPick)
                }
            }
        }
    }
}

@Composable
private fun LevelHeader(levels: List<Level>, progress: Progress, onBack: () -> Unit) {
    val white = Color.White
    val earned = levels.sumOf { progress.starsFor(it.id) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(48.dp)
                .background(white.copy(alpha = 0.12f), CircleShape)
                .border(2.dp, white.copy(alpha = 0.2f), CircleShape)
                .clickable(role = Role.Button, onClick = onBack)
                .semantics { contentDescription = "Back" },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(22.dp)) {
                val st = Stroke(width = size.width * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val p = Path().apply {
                    moveTo(size.width * 0.9f, size.height * 0.5f); lineTo(size.width * 0.12f, size.height * 0.5f)
                    moveTo(size.width * 0.46f, size.height * 0.14f); lineTo(size.width * 0.1f, size.height * 0.5f); lineTo(size.width * 0.46f, size.height * 0.86f)
                }
                drawPath(p, white, style = st)
            }
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .cartoon(corner = 16.dp, border = 3.dp, shadow = 4.dp, top = zones[0].top, bottom = zones[0].bottom)
                    .padding(horizontal = 26.dp, vertical = 4.dp),
            ) { CartoonText("Levels", 32.sp) }
        }
        Row(
            Modifier
                .background(white.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                .border(2.dp, white.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .semantics(mergeDescendants = true) { contentDescription = "$earned of ${levels.size * 3} stars" },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val painter = LocalGemPainter.current
            Canvas(Modifier.size(22.dp)) { painter.drawStarShape(this, size.width / 2, size.height / 2, size.width / 2, GemColors.Star) }
            Text("$earned/${levels.size * 3}", Modifier.padding(start = 6.dp), color = white, style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
private fun LevelRow(
    index: Int, levels: List<Level>, progress: Progress, current: Int, reduceMotion: Boolean, onPick: (Int) -> Unit,
) {
    val level = levels[index]
    val unlocked = progress.isUnlocked(levels, index)
    val stars = progress.starsFor(level.id)
    val isCurrent = index == current && unlocked && stars == 0
    val zoneStart = index % ZONE_SIZE == 0
    val top = if (zoneStart) BANNER_H else 0.dp
    val nextTop = if ((index + 1) % ZONE_SIZE == 0) BANNER_H else 0.dp
    val hasNext = index < levels.lastIndex
    val done = stars > 0

    BoxWithConstraints(Modifier.fillMaxWidth().height(top + ROW_H)) {
        val w = maxWidth
        Canvas(Modifier.fillMaxSize()) {
            if (!hasNext) return@Canvas
            val x0 = nodeX(index) * size.width
            val y0 = (top + CENTER).toPx()
            val x1 = nodeX(index + 1) * size.width
            val y1 = (top + ROW_H + nextTop + CENTER).toPx()
            val mid = (y0 + y1) / 2f
            val path = Path().apply { moveTo(x0, y0); cubicTo(x0, mid, x1, mid, x1, y1) }
            drawPath(
                path, if (done) GemColors.FrameTop else Color.White.copy(alpha = 0.3f),
                style = Stroke(6.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.1f, 16.dp.toPx()))),
            )
        }
        if (zoneStart) ZoneBanner(index / ZONE_SIZE, levels[index].id, levels[minOf(index + ZONE_SIZE - 1, levels.lastIndex)].id)

        Column(
            Modifier.offset(x = w * nodeX(index) - 48.dp, y = top).width(96.dp).height(ROW_H),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val d = if (isCurrent) 84.dp else 64.dp
            Spacer(Modifier.height(CENTER - d / 2))
            LevelNode(level.id, d, unlocked, done, isCurrent, reduceMotion) { onPick(index) }
            if (done) {
                Spacer(Modifier.height(4.dp))
                StarsRow(stars, 20.dp)
            } else if (isCurrent) {
                Box(
                    Modifier
                        .offset(y = (-10).dp)
                        .background(Color.White, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                ) { Text("PLAY", color = GemColors.FrameOutline, style = MaterialTheme.typography.labelSmall) }
            }
        }
    }
}

private class ZoneName(val name: String, val gem: com.gemmatch.game.model.GemType)

private val zoneNames = listOf(
    ZoneName("Ruby Meadow", com.gemmatch.game.model.GemType.RUBY),
    ZoneName("Emerald Woods", com.gemmatch.game.model.GemType.EMERALD),
    ZoneName("Sapphire Bay", com.gemmatch.game.model.GemType.SAPPHIRE),
    ZoneName("Citrine Dunes", com.gemmatch.game.model.GemType.CITRINE),
    ZoneName("Amethyst Hollow", com.gemmatch.game.model.GemType.AMETHYST),
    ZoneName("Opal Isles", com.gemmatch.game.model.GemType.OPAL),
    ZoneName("Quartz Peaks", com.gemmatch.game.model.GemType.QUARTZ),
    ZoneName("Turquoise Lagoon", com.gemmatch.game.model.GemType.TURQUOISE),
    ZoneName("Ruby Canyon", com.gemmatch.game.model.GemType.RUBY),
    ZoneName("Starlit Summit", com.gemmatch.game.model.GemType.OPAL),
)

@Composable
private fun ZoneBanner(zone: Int, from: Int, to: Int) {
    val z = zones[zone % zones.size]
    val zn = zoneNames.getOrNull(zone)
    val name = zn?.name ?: "Zone ${zone + 1}"
    val painter = LocalGemPainter.current
    val shadow = Shadow(GemColors.FrameOutline, Offset(2f, 3f), 0f)
    Box(Modifier.fillMaxWidth().height(BANNER_H), contentAlignment = Alignment.Center) {
        Row(
            Modifier
                .fillMaxWidth(0.8f)
                .height(44.dp)
                .cartoon(corner = 14.dp, border = 3.dp, shadow = 3.dp, top = z.top, bottom = z.bottom)
                .padding(horizontal = 10.dp)
                .semantics(mergeDescendants = true) { contentDescription = "$name, levels $from to $to" },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (zn != null) Canvas(Modifier.size(32.dp)) { painter.drawGem(this, zn.gem, com.gemmatch.game.model.Special.NONE, size.width / 2, size.height / 2, size.width, 1f, 1f) }
            Text(
                name, Modifier.weight(1f).padding(start = 8.dp), color = Color.White, maxLines = 1,
                style = MaterialTheme.typography.headlineSmall.copy(shadow = shadow),
            )
            Text("$from–$to", color = Color.White, style = MaterialTheme.typography.labelSmall.copy(shadow = shadow))
        }
    }
}

@Composable
private fun LevelNode(id: Int, d: Dp, unlocked: Boolean, done: Boolean, isCurrent: Boolean, reduceMotion: Boolean, onClick: () -> Unit) {
    val pulse = if (isCurrent && !reduceMotion) {
        rememberInfiniteTransition(label = "node").animateFloat(
            0f, 1f, infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "nodePulse",
        )
    } else null
    val top = when { done -> GemColors.FrameTop; isCurrent -> GemColors.BtnTop; unlocked -> GemColors.BtnAltTop; else -> GemColors.LockedTop }
    val bottom = when { done -> GemColors.FrameBottom; isCurrent -> GemColors.BtnBottom; unlocked -> GemColors.BtnAltBottom; else -> GemColors.LockedBottom }
    Box(
        Modifier.size(d).drawBehind {
            if (isCurrent) {
                val p = pulse?.value ?: 0.5f
                drawCircle(GemColors.BtnTop, size.minDimension / 2f + 12.dp.toPx() * p, alpha = 0.4f * (1f - p))
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { val s = 1f + 0.05f * (pulse?.value ?: 0f); scaleX = s; scaleY = s }
                .cartoon(corner = d / 2, border = 3.dp, shadow = 4.dp, top = top, bottom = bottom)
                .clickable(enabled = unlocked, role = Role.Button, onClick = onClick)
                .semantics { contentDescription = if (unlocked) "Level $id" else "Level $id, locked" },
            contentAlignment = Alignment.Center,
        ) {
            if (unlocked) {
                Text(
                    "$id", color = Color.White,
                    style = (if (isCurrent) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineMedium)
                        .copy(shadow = Shadow(GemColors.FrameOutline, Offset(2f, 3f), 0f)),
                )
            } else {
                Padlock()
            }
        }
    }
}

@Composable
private fun Padlock() {
    Canvas(Modifier.size(28.dp)) {
        val w = size.width
        val h = size.height
        val c = GemColors.LockedText
        drawArc(c, 180f, 180f, false, Offset(w * 0.28f, h * 0.1f), Size(w * 0.44f, h * 0.56f), style = Stroke(w * 0.11f, cap = StrokeCap.Round))
        drawRoundRect(c, Offset(w * 0.15f, h * 0.42f), Size(w * 0.7f, h * 0.5f), CornerRadius(w * 0.1f))
        drawCircle(GemColors.LockedBottom, w * 0.07f, Offset(w * 0.5f, h * 0.63f))
        drawRect(GemColors.LockedBottom, Offset(w * 0.47f, h * 0.63f), Size(w * 0.06f, h * 0.14f))
    }
}
