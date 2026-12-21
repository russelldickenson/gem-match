package com.gemmatch.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gemmatch.R
import com.gemmatch.ui.theme.GemColors
import kotlinx.coroutines.delay

/**
 * The title art: springs in on launch, and every few seconds a diagonal shine sweeps across it
 * (clipped to the logo's own pixels). Still when [reduceMotion] is on.
 */
@Composable
fun AnimatedLogo(reduceMotion: Boolean, modifier: Modifier = Modifier) {
    val intro = remember { Animatable(if (reduceMotion) 1f else 0.6f) }
    LaunchedEffect(Unit) {
        if (!reduceMotion) intro.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow))
    }
    // The shine only advances while sweeping, so the offscreen logo layer is not invalidated
    // every frame through the long pause between sweeps.
    val sweep = remember { Animatable(1f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) { sweep.snapTo(1f); return@LaunchedEffect }
        while (true) {
            delay(SHINE_PAUSE_MS)
            sweep.snapTo(0f)
            sweep.animateTo(1f, tween(SHINE_SWEEP_MS, easing = LinearEasing))
        }
    }
    Image(
        painter = painterResource(R.drawable.logo),
        contentDescription = "Gem Match",
        modifier = modifier
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
                scaleX = intro.value
                scaleY = intro.value
                alpha = ((intro.value - 0.6f) / 0.3f).coerceIn(0f, 1f)
            }
            .drawWithContent {
                drawContent()
                // the sweep takes the first 35% of each cycle, the rest is a pause
                if (reduceMotion) return@drawWithContent
                val p = sweep.value / 0.35f
                if (p > 1f) return@drawWithContent
                val w = size.width
                val cx = -0.25f * w + p * 1.5f * w
                val half = w * 0.12f
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.75f), Color.Transparent),
                        start = Offset(cx - half, 0f), end = Offset(cx + half, half * 0.6f),
                    ),
                    blendMode = BlendMode.SrcAtop,
                )
            },
        contentScale = ContentScale.FillWidth,
    )
}

private const val SHINE_SWEEP_MS = 1750
private const val SHINE_PAUSE_MS = 3250L

/** The loud call to action: gold arcade key, 78dp tall (70dp face + 8dp wall), navy 24sp label. */
@Composable
fun PlayButton(
    onClick: () -> Unit, modifier: Modifier = Modifier, label: String = "PLAY",
    glyph: CartoonGlyph = CartoonGlyph.Play, chevron: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press = animateFloatAsState(if (pressed) 1f else 0f, tween(70), label = "keyPress")
    val wall = 8.dp
    Box(
        modifier
            .fillMaxWidth()
            .height(78.dp)
            .arcadeKey(GoldKey, wall, { press.value }, sheen = true)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
            .keyPressOffset({ press.value }, wall)
            .padding(start = 16.dp, end = 16.dp, bottom = wall),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CartoonIcon(glyph, 26.dp, tint = GoldKey.label)
            Spacer(Modifier.width(10.dp))
            Text(
                label, color = GoldKey.label, maxLines = 1, softWrap = false,
                style = androidx.compose.material3.MaterialTheme.typography.headlineMedium.copy(fontSize = 24.sp, lineHeight = 26.sp),
            )
        }
        if (chevron) KeyChevron(GoldKey.label, 22.dp, Modifier.align(Alignment.CenterEnd))
    }
}
