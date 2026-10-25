package com.gemmatch.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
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
        Column(Modifier.fillMaxSize().systemBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            TopBar(level, ui.movesLeft, onPause = vm::pause)
            GoalBar(level, ui)
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                val span = 1f + 2 * BoardRenderer.MARGIN_FRACTION / 1f * 0f // keep explicit: margin counted below
                val m = 2 * BoardRenderer.MARGIN_FRACTION
                val cellDp = minOf(maxWidth / (level.cols + m), maxHeight / (level.rows + m))
                BoardCanvas(
                    animator = animator, renderer = renderer, rows = level.rows, cols = level.cols,
                    cellDp = cellDp, inputEnabled = !ui.busy && ui.dialog == GameDialog.None,
                    onSwap = vm::onSwap, onInteract = { interactions++ },
                )
                if (span < 0f) Box {}
            }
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
        GameDialog.Pause -> GameDialogFrame(onDismiss = vm::resume) {
            DialogTitle("Paused")
            GemButton("Resume", vm::resume, Modifier.fillMaxWidth())
            GemButton("Restart", onReplay, Modifier.fillMaxWidth(), primary = false)
            GemButton("Quit to Level Select", onLevelSelect, Modifier.fillMaxWidth(), primary = false)
        }
        is GameDialog.Won -> GameDialogFrame(onDismiss = null) {
            DialogTitle("Level complete")
            StarsRow(d.stars, 56.dp, animate = true)
            val motion = !reduceMotion
            if (d.hasNext) {
                GemButton("Next Level", onNext, Modifier.fillMaxWidth().entrance(450, motion), icon = CartoonGlyph.Next, sheen = true)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GemButton(
                    "Replay", onReplay, Modifier.weight(0.85f).entrance(560, motion), primary = !d.hasNext,
                    icon = CartoonGlyph.Replay, sheen = !d.hasNext, compact = true,
                )
                GemButton(
                    "Level Select", onLevelSelect, Modifier.weight(1.15f).entrance(620, motion), primary = false,
                    icon = CartoonGlyph.Grid, compact = true,
                )
            }
        }
        GameDialog.Lost -> GameDialogFrame(onDismiss = null) {
            DialogTitle("Out of moves")
            GemButton("Try Again", onReplay, Modifier.fillMaxWidth())
            GemButton("Level Select", onLevelSelect, Modifier.fillMaxWidth(), primary = false)
        }
    }
}

@Composable
private fun TopBar(level: Level, movesLeft: Int, onPause: () -> Unit) {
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
        Column(
            Modifier.semantics { contentDescription = "$movesLeft moves left" },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CartoonText("$movesLeft", 52.sp)
            Text("MOVES", fontSize = 12.sp, color = GemColors.TextDim, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
    }
}
@Composable
private fun GoalBar(level: Level, ui: GameUiState) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        level.goals.forEachIndexed { i, g ->
            GoalChip(g, ui.goalCounts.getOrElse(i) { 0 }, pulseKey = if (ui.goalPulse.first == i) ui.goalPulse.second else 0)
        }
    }
}

@Composable
private fun GoalChip(goal: Goal, count: Int, pulseKey: Int) {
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
    }
    Row(
        Modifier
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .flatPlate(corner = 18.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .semantics { contentDescription = "$name: $count of ${goal.count}${if (done) ", complete" else ""}" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(34.dp)) {
            when (goal) {
                is Goal.Collect -> painter.drawGem(this, goal.gem, com.gemmatch.game.model.Special.NONE, size.width / 2, size.height / 2, size.width, 1f, 1f)
                is Goal.BreakRocks -> painter.drawRock(this, 2, size.width / 2, size.height / 2, size.width, 1f, 1f)
            }
        }
        Text(
            "  $count / ${goal.count}  ", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Color.White,
        )
        if (done) CheckMark()
    }
}

@Composable
private fun DialogTitle(text: String) {
    CartoonText(text, 36.sp)
}

@Composable
private fun GameDialogFrame(onDismiss: (() -> Unit)?, content: @Composable () -> Unit) {
    Dialog(onDismissRequest = { onDismiss?.invoke() }) {
        // orange cartoon frame around a navy well, like the board
        Box(Modifier.fillMaxWidth().padding(bottom = 8.dp).cartoon(corner = 32.dp, border = 4.dp, shadow = 6.dp).padding(10.dp)) {
            Column(
                Modifier.fillMaxWidth().background(GemColors.Panel, RoundedCornerShape(24.dp)).padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) { content() }
        }
    }
}
