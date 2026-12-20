package com.gemmatch.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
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
    val t = rememberInfiniteTransition(label = "logo")
    val sweep = if (reduceMotion) null else t.animateFloat(
        0f, 1f, infiniteRepeatable(tween(5000, easing = LinearEasing), RepeatMode.Restart), label = "shine",
    )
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
                val p = (sweep?.value ?: return@drawWithContent) / 0.35f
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

/** The loud call to action: big gold cartoon plate with a white label. */
@Composable
fun PlayButton(onClick: () -> Unit, modifier: Modifier = Modifier, label: String = "PLAY", widthFraction: Float = 0.72f,
    glyph: CartoonGlyph = CartoonGlyph.Play, fontSize: androidx.compose.ui.unit.TextUnit = 24.sp,
) {
    Row(
        modifier
            .fillMaxWidth(widthFraction)
            .height(76.dp)
            .cartoon(corner = 28.dp, border = 4.dp, shadow = 6.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        CartoonIcon(glyph, (fontSize.value * 1.1f).dp, flatColor = Color.White)
        Spacer(Modifier.width(12.dp))
        Text(
            label, color = Color.White, maxLines = 1, softWrap = false,
            style = androidx.compose.material3.MaterialTheme.typography.headlineMedium.copy(
                fontSize = fontSize, lineHeight = fontSize * 1.05f,
                shadow = Shadow(GemColors.FrameOutline, Offset(2f, 4f), 0f),
            ),
        )
    }
}
