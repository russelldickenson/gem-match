package com.gemmatch.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gemmatch.GemMatchApp
import com.gemmatch.data.Progress
import com.gemmatch.game.model.Level
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface Screen {
    data object Menu : Screen
    data object LevelSelect : Screen
    /** [attempt] changes on every (re)start so a fresh GameViewModel is created. */
    data class Game(val index: Int, val attempt: Int) : Screen
}

class AppViewModel(private val app: GemMatchApp) : ViewModel() {
    val levels: List<Level> = app.levels.levels
    val loadErrors: List<String> = app.levels.errors

    private val _screen = MutableStateFlow<Screen>(Screen.Menu)
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    val progress: StateFlow<Progress> = app.progress.progress
        .stateIn(viewModelScope, SharingStarted.Eagerly, Progress())

    private var attempts = 0

    init {
        progress.onEach { app.sound.enabled = it.soundOn }.launchIn(viewModelScope)
    }

    fun toMenu() { _screen.value = Screen.Menu }
    fun toLevelSelect() { _screen.value = Screen.LevelSelect }

    fun startLevel(index: Int) {
        if (index !in levels.indices) return
        if (!progress.value.isUnlocked(levels, index)) return
        _screen.value = Screen.Game(index, ++attempts)
    }

    fun play() { if (levels.isNotEmpty()) startLevel(progress.value.nextUnfinished(levels)) }

    fun setSound(on: Boolean) { viewModelScope.launch { app.progress.setSound(on) } }
    fun setReduceMotion(on: Boolean) { viewModelScope.launch { app.progress.setReduceMotion(on) } }
}
