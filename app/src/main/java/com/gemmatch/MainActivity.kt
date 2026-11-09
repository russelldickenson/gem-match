package com.gemmatch

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import com.gemmatch.game.ui.GameScreen
import com.gemmatch.game.ui.GameViewModel
import com.gemmatch.game.ui.GemPainter
import com.gemmatch.ui.AppViewModel
import com.gemmatch.ui.LevelSelect
import com.gemmatch.ui.LocalGemPainter
import com.gemmatch.ui.MainMenu
import com.gemmatch.ui.Screen
import com.gemmatch.ui.theme.GemMatchTheme

class MainActivity : ComponentActivity() {
    private val appVm: AppViewModel by viewModels {
        viewModelFactory { initializer { AppViewModel(application as GemMatchApp) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT), navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        val app = application as GemMatchApp
        setContent {
            GemMatchTheme {
                val painter = remember { GemPainter(app.art) }
                CompositionLocalProvider(LocalGemPainter provides painter) {
                    GemMatchRoot(appVm, app)
                }
            }
        }
    }
}

@Composable
fun GemMatchRoot(appVm: AppViewModel, app: GemMatchApp) {
    val screen by appVm.screen.collectAsStateWithLifecycle()
    val progress by appVm.progress.collectAsStateWithLifecycle()
    when (val s = screen) {
        Screen.Menu -> MainMenu(
            progress, appVm.loadErrors, appVm.levels.isNotEmpty(), appVm.levels,
            onPlay = appVm::play, onLevelSelect = appVm::toLevelSelect,
            onSound = appVm::setSound, onReduceMotion = appVm::setReduceMotion,
        )
        Screen.LevelSelect -> LevelSelect(appVm.levels, progress, appVm::startLevel, appVm::toMenu)
        is Screen.Game -> {
            val vm: GameViewModel = viewModel(
                key = "game-${s.index}-${s.attempt}",
                factory = viewModelFactory { initializer { GameViewModel(app, appVm.levels, s.index) } },
            )
            GameScreen(
                vm = vm,
                reduceMotion = progress.reduceMotion,
                soundOn = progress.soundOn,
                onSound = appVm::setSound,
                onReduceMotion = appVm::setReduceMotion,
                onNext = { appVm.startLevel(s.index + 1) },
                onReplay = { appVm.startLevel(s.index) },
                onLevelSelect = appVm::toLevelSelect,
            )
        }
    }
}
