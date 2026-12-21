package com.gemmatch.game.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gemmatch.GemMatchApp
import com.gemmatch.game.model.Goal
import com.gemmatch.game.model.Level
import com.gemmatch.ui.CartoonText
import com.gemmatch.ui.CartoonGlyph
import com.gemmatch.ui.CheckMark
import com.gemmatch.ui.cartoon
import com.gemmatch.ui.entrance
import com.gemmatch.ui.flatPlate
import com.gemmatch.ui.GemButton
import com.gemmatch.ui.LocalGemPainter
import com.gemmatch.ui.PauseButton
import com.gemmatch.ui.StarsRow
import com.gemmatch.ui.theme.GemColors
import kotlinx.coroutines.delay

@Composable
fun GameScreen(
    vm: GameViewModel,
    reduceMotion: Boolean,
    soundOn: Boolean,
    onSound: (Boolean) -> Unit,
    onReduceMotion: (Boolean) -> Unit,
    onNext: () -> Unit,
    onReplay: () -> Unit,
    onLevelSelect: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as GemMatchApp
    val painter = LocalGemPainter.current
    val renderer = remember { BoardRenderer(painter, app.art) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val level = vm.level
    val animator = remember(vm) { BoardAnimator(vm.engine.board.copy()) }
    animator.reduceMotion = reduceMotion

    LaunchedEffect(animator) {
        vm.playbacks.collect { steps ->
            animator.play(steps) { vm.onStepStart(it) }
            vm.onPlaybackFinished()
        }
    }

    // idle hint after 6 seconds without input
    var interactions by remember { mutableIntStateOf(0) }
    LaunchedEffect(ui.busy, ui.dialog, interactions) {
        animator.hint = null
        if (!ui.busy && ui.dialog == GameDialog.None) {
            delay(6000)
            animator.hint = vm.hint()
        }
    }

    BackHandler(enabled = ui.dialog == GameDialog.None) { vm.pause() }

    Box(Modifier.fillMaxSize()) {
        val bg = app.art.boardBackground
        if (bg != null) {
            Image(bg, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(GemColors.BackdropLight, GemColors.Backdrop))))
        }
        Column(
            Modifier.fillMaxSize().systemBarsPadding().then(if (ui.dialog != GameDialog.None) Modifier.blur(8.dp) else Modifier),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TopBar(level, ui.movesLeft, reduceMotion, onPause = vm::pause)
            GoalBar(level, ui)
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                val m = 2 * BoardRenderer.MARGIN_FRACTION
                val cellDp = minOf(maxWidth / (level.cols + m), maxHeight / (level.rows + m))
                BoardCanvas(
                    animator = animator, renderer = renderer, rows = level.rows, cols = level.cols,
                    cellDp = cellDp, inputEnabled = !ui.busy && ui.dialog == GameDialog.None,
                    hammerArmed = ui.hammerArmed, onSwap = vm::onSwap, onHammer = vm::onHammer,
                    onInteract = { interactions++ },
                )
            }
            if (level.id >= com.gemmatch.data.BOOSTERS_FROM_LEVEL) {
                BoosterBar(
                    app.art, ui.hammers, ui.shuffles, ui.hammerArmed, enabled = !ui.busy && ui.dialog == GameDialog.None,
                    onHammer = vm::toggleHammer, onShuffle = vm::onShuffleBooster,
                )
            }
        }
        if (ui.dialog != GameDialog.None) {
            Box(
                Modifier.fillMaxSize().background(
                    Brush.radialGradient(0.4f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.55f)),
                ),
            )
        }
        ui.message?.let { msg ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    msg, Modifier.background(GemColors.Backdrop.copy(alpha = 0.92f), RoundedCornerShape(20.dp)).padding(horizontal = 24.dp, vertical = 14.dp),
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        }
    }

    when (val d = ui.dialog) {
        GameDialog.None -> {}
        GameDialog.Pause -> GameDialogFrame(
            onDismiss = vm::resume, reduceMotion = reduceMotion,
            hero = { HeroGems(level.gemTypes, reduceMotion) },
        ) {
            PauseContent(level, ui, soundOn, reduceMotion, onSound, onReduceMotion, vm::resume, onReplay, onLevelSelect)
        }
        is GameDialog.Won -> GameDialogFrame(
            onDismiss = null, reduceMotion = reduceMotion, confetti = true, heroHeight = 120.dp,
            hero = { WinStars(d.stars, reduceMotion) },
        ) {
            WinContent(level, d, reduceMotion, onNext, onReplay, onLevelSelect)
        }
        is GameDialog.ShowTip -> GameDialogFrame(
            onDismiss = vm::dismissTip, reduceMotion = reduceMotion,
            hero = { TipHero(d.tip, app.art) },
        ) {
            TipContent(d.tip, vm::dismissTip)
        }
        GameDialog.Lost -> GameDialogFrame(
            onDismiss = null, reduceMotion = reduceMotion,
            hero = { HeroGems(level.gemTypes, reduceMotion, sad = true) },
        ) {
            LostContent(level, ui, reduceMotion, onReplay, onLevelSelect)
        }
    }
}

@Composable
private fun TopBar(level: Level, movesLeft: Int, reduceMotion: Boolean, onPause: () -> Unit) {
    val low = movesLeft in 1..LOW_MOVES
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(Modifier.height(52.dp).flatPlate(corner = 16.dp).padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                Text("Level ${level.id}", style = MaterialTheme.typography.titleLarge)
            }
            PauseButton(onPause)
        }
        Spacer(Modifier.height(20.dp))
        // running low: the number turns red and pulses, and the last move says so in words
        val pulse = if (low && !reduceMotion) {
            rememberInfiniteTransition(label = "lowMoves").animateFloat(
                1f, 1.12f, infiniteRepeatable(tween(450, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "lowMovesPulse",
            ).value
        } else 1f
        Column(
            Modifier.semantics { contentDescription = if (movesLeft == 1) "Last move" else "$movesLeft moves left" },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CartoonText(
                "$movesLeft", 52.sp, Modifier.graphicsLayer { scaleX = pulse; scaleY = pulse },
                brush = if (low) LowMovesBrush else null,
            )
            Text(
                if (movesLeft == 1) "LAST MOVE!" else "MOVES",
                style = MaterialTheme.typography.labelSmall, color = if (low) GemColors.Danger else GemColors.TextDim,
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun GoalBar(level: Level, ui: GameUiState, compact: Boolean = false) {
    // compact (inside dialogs) wraps onto a second line instead of overflowing
    androidx.compose.foundation.layout.FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = if (compact) 0.dp else 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        level.goals.forEachIndexed { i, g ->
            GoalChip(g, ui.goalCounts.getOrElse(i) { 0 }, pulseKey = if (ui.goalPulse.first == i) ui.goalPulse.second else 0, compact = compact)
        }
    }
}

@Composable
private fun GoalChip(goal: Goal, count: Int, pulseKey: Int, compact: Boolean = false) {
    val painter = LocalGemPainter.current
    val scale = remember { Animatable(1f) }
    LaunchedEffect(pulseKey) {
        if (pulseKey > 0) {
            scale.animateTo(1.2f, androidx.compose.animation.core.tween(75))
            scale.animateTo(1f, androidx.compose.animation.core.tween(75))
        }
    }
    val done = count >= goal.count
    val name = when (goal) {
        is Goal.Collect -> goal.gem.id
        is Goal.BreakRocks -> "rocks"
        is Goal.BreakIce -> "ice"
    }
    // Reserve the width of the widest label ("23 / 23") and draw the completion tick over the
    // goal icon, so a count ticking over into double digits or completing never widens the chip
    // and makes the bar reflow onto another line mid-level.
    val style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val widest = if (compact) "${goal.count}/${goal.count}" else "${goal.count} / ${goal.count}"
    val labelWidth = remember(goal.count, compact, style, measurer, density) {
        with(density) { measurer.measure(widest, style, maxLines = 1, softWrap = false).size.width.toDp() }
    }
    Row(
        Modifier
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .flatPlate(corner = 18.dp)
            .padding(horizontal = if (compact) 9.dp else 12.dp, vertical = if (compact) 6.dp else 8.dp)
            .semantics { contentDescription = "$name: $count of ${goal.count}${if (done) ", complete" else ""}" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(if (compact) 26.dp else 34.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.matchParentSize()) {
                when (goal) {
                    is Goal.Collect -> painter.drawGem(this, goal.gem, com.gemmatch.game.model.Special.NONE, size.width / 2, size.height / 2, size.width, 1f, 1f)
                    is Goal.BreakRocks -> painter.drawRock(this, 2, size.width / 2, size.height / 2, size.width, 1f, 1f)
                    is Goal.BreakIce -> drawIceTile(2, size.width / 2, size.height / 2, size.width)
                }
            }
            if (done) {
                Box(
                    Modifier.align(Alignment.BottomEnd).size(if (compact) 14.dp else 16.dp).background(GemColors.Panel, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { CheckMark(Modifier.size(if (compact) 10.dp else 12.dp)) }
            }
        }
        Text(
            if (compact) "$count/${goal.count}" else "$count / ${goal.count}",
            Modifier.padding(horizontal = if (compact) 6.dp else 8.dp).widthIn(min = labelWidth),
            style = style,
            color = Color.White, maxLines = 1, softWrap = false, textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun GameDialogFrame(
    onDismiss: (() -> Unit)?, reduceMotion: Boolean, hero: (@Composable () -> Unit)? = null, heroHeight: Dp = 96.dp,
    confetti: Boolean = false, content: @Composable () -> Unit,
) {
    val art = (LocalContext.current.applicationContext as GemMatchApp).art
    // confetti needs a window-sized dialog so the paper can fall past the card
    Dialog(onDismissRequest = { onDismiss?.invoke() }, properties = DialogProperties(usePlatformDefaultWidth = !confetti)) {
        // springs in with a little overshoot
        val enter = remember { Animatable(if (reduceMotion) 1f else 0.82f) }
        LaunchedEffect(Unit) {
            if (!reduceMotion) enter.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow))
        }
        Box(if (confetti) Modifier.fillMaxSize() else Modifier, contentAlignment = Alignment.Center) {
            if (confetti && !reduceMotion) Confetti(Modifier.fillMaxSize())
            Box(
                Modifier
                    .then(if (confetti) Modifier.padding(horizontal = 24.dp).widthIn(max = 480.dp) else Modifier)
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = enter.value
                        scaleY = enter.value
                        alpha = ((enter.value - 0.82f) / 0.12f).coerceIn(0f, 1f)
                    },
            ) {
                DialogCard(hero, heroHeight, content)
            }
        }
    }
}

/** The pause-style card: orange cartoon frame around a navy well, with an optional hero overlapping the top edge. */
@Composable
internal fun DialogCard(hero: (@Composable () -> Unit)?, heroHeight: Dp = 96.dp, content: @Composable () -> Unit) {
    val art = (LocalContext.current.applicationContext as GemMatchApp).art
    Box {
    // orange cartoon frame around a navy well, like the board
    Box(Modifier.fillMaxWidth().padding(top = if (hero != null) heroHeight - 50.dp else 0.dp, bottom = 8.dp).cartoon(corner = 32.dp, border = 4.dp, shadow = 6.dp).padding(10.dp)) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(WellTop, GemColors.Panel)))
                .drawBehind {
                    drawRoundRect(Color.White, Offset.Zero, Size(size.width, size.height * 0.28f), CornerRadius(24.dp.toPx()), alpha = 0.06f)
                    val bmp = art.sparkles[1] ?: return@drawBehind
                    val d = 16.dp.toPx().toInt()
                    for (p in SPARKLE_SPOTS) {
                        drawImage(
                            bmp, srcSize = IntSize(bmp.width, bmp.height),
                            dstOffset = IntOffset((p.x * size.width).toInt(), (p.y * size.height).toInt()), dstSize = IntSize(d, d), alpha = 0.4f,
                        )
                    }
                }
                .padding(start = 22.dp, end = 22.dp, bottom = 22.dp, top = if (hero != null) heroHeight - 52.dp else 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) { content() }
    }
    hero?.let { Box(Modifier.align(Alignment.TopCenter)) { it() } }
    }
}

/** Moves at or below this get the warning treatment. */
private const val LOW_MOVES = 4
private val LowMovesBrush = Brush.verticalGradient(listOf(Color(0xFFFF9AA8), Color(0xFFE0455E)))
private val WellTop = Color(0xFF34509D)
private val SPARKLE_SPOTS = listOf(Offset(0.08f, 0.14f), Offset(0.86f, 0.3f), Offset(0.14f, 0.76f), Offset(0.84f, 0.86f))
