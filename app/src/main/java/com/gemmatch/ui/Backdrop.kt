package com.gemmatch.ui

import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.gemmatch.GemMatchApp
import com.gemmatch.ui.theme.GemColors
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

private class Floater(
    val x: Float, val size: Float, val loops: Int, val phase: Float, val spin: Float, val gem: Int, val alpha: Float,
)

private class Twinkle(val x: Float, val y: Float, val size: Float, val loops: Int, val phase: Float, val sprite: Int)

private const val CYCLE_NANOS = 60_000_000_000L
private const val FRAME_NANOS = 33_333_333L

/**
 * Menu backdrop: indigo gradient, a glow behind the logo, big soft gems drifting upward, twinkling sparkles and a
 * corner vignette. Each element loops a whole number of times per cycle, so the wrap is seamless.
 * With [reduceMotion] everything is drawn once, still.
 */
@Composable
fun AnimatedBackdrop(reduceMotion: Boolean, glowY: Float) {
    val art = (LocalContext.current.applicationContext as GemMatchApp).art
    val floaters = remember {
        val rnd = Random(11)
        List(11) {
            val size = 0.14f + rnd.nextFloat() * 0.22f
            Floater(
                x = rnd.nextFloat(), size = size, loops = 1 + rnd.nextInt(3), phase = rnd.nextFloat(),
                spin = if (rnd.nextBoolean()) 1f else -1f, gem = rnd.nextInt(art.gems.size),
                // bigger reads as nearer, so a touch brighter
                alpha = 0.10f + size * 0.35f,
            )
        }
    }
    val twinkles = remember {
        val rnd = Random(5)
        List(16) { Twinkle(rnd.nextFloat(), rnd.nextFloat(), 0.03f + rnd.nextFloat() * 0.05f, 1 + rnd.nextInt(3), rnd.nextFloat(), rnd.nextInt(5)) }
    }
    // The drift and twinkles are slow, so step the clock at ~30 fps instead of every vsync: the
    // full-screen backdrop then redraws half as often on 60 Hz screens and a quarter as often on 120 Hz.
    val clock = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) { clock.floatValue = 0f; return@LaunchedEffect }
        val start = withInfiniteAnimationFrameNanos { it }
        var last = start
        while (true) {
            withInfiniteAnimationFrameNanos { now ->
                if (now - last >= FRAME_NANOS) {
                    last = now
                    clock.floatValue = ((now - start) % CYCLE_NANOS) / CYCLE_NANOS.toFloat()
                }
            }
        }
    }

    Box(
        Modifier.fillMaxSize().drawWithCache {
            val w = size.width
            val h = size.height
            val sky = Brush.verticalGradient(listOf(GemColors.BackdropTop, GemColors.BackdropMid, GemColors.BackdropBottom))
            val glowC = Offset(w / 2f, h * glowY)
            val glow = Brush.radialGradient(listOf(GemColors.BackdropGlow.copy(alpha = 0.55f), Color.Transparent), glowC, w * 0.9f)
            val vignette = Brush.radialGradient(
                0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.5f),
                center = Offset(w / 2f, h / 2f), radius = max(w, h) * 0.75f,
            )
            onDrawBehind {
                val t = clock.floatValue
                drawRect(sky)
                drawRect(glow)
                for (f in floaters) {
                    val bmp = art.gems[f.gem] ?: continue
                    val d = f.size * w
                    val yy = (h + d) - ((f.phase + t * f.loops) % 1f) * (h + 2 * d)
                    val cx = f.x * w + sin(2 * PI * (t * f.loops + f.phase)).toFloat() * d * 0.25f
                    rotate(f.spin * (t * f.loops * 360f) + f.phase * 90f, Offset(cx, yy)) {
                        drawImage(
                            bmp, srcSize = IntSize(bmp.width, bmp.height),
                            dstOffset = IntOffset((cx - d / 2).toInt(), (yy - d / 2).toInt()), dstSize = IntSize(d.toInt(), d.toInt()),
                            alpha = f.alpha, filterQuality = FilterQuality.Medium,
                        )
                    }
                }
                for (s in twinkles) {
                    val bmp = art.sparkles[s.sprite] ?: continue
                    val k = sin(PI * ((t * s.loops * 4 + s.phase) % 1f)).toFloat()
                    if (k <= 0.02f) continue
                    val d = s.size * w * (0.6f + 0.6f * k)
                    drawImage(
                        bmp, srcSize = IntSize(bmp.width, bmp.height),
                        dstOffset = IntOffset((s.x * w - d / 2).toInt(), (s.y * h - d / 2).toInt()), dstSize = IntSize(d.toInt(), d.toInt()),
                        alpha = k * 0.85f,
                    )
                }
                drawRect(vignette)
            }
        },
    ) {}
}
