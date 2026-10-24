package com.gemmatch

import android.app.Application
import com.gemmatch.audio.SoundManager
import com.gemmatch.data.LevelRepository
import com.gemmatch.data.ProgressRepository
import com.gemmatch.data.progressDataStore
import com.gemmatch.game.ui.GemArt

/** Tiny service holder; no network, no analytics. */
class GemMatchApp : Application() {
    val levels by lazy { LevelRepository(this) }
    val progress by lazy { ProgressRepository(progressDataStore) }
    val sound by lazy { SoundManager(this) }
    val art by lazy { GemArt(this) }
}
