package com.gemmatch.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gemmatch.game.model.Level
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.progressDataStore: DataStore<Preferences> by preferencesDataStore(name = "progress")

data class Progress(
    val stars: Map<Int, Int> = emptyMap(),
    val highestUnlocked: Int = 1,
    val soundOn: Boolean = true,
    val reduceMotion: Boolean = false,
) {
    fun starsFor(levelId: Int) = stars[levelId] ?: 0

    /** A level unlocks when the previous level in the list has been won. */
    fun isUnlocked(levels: List<Level>, index: Int) = index == 0 || starsFor(levels[index - 1].id) > 0

    /** Index of the first unfinished level, or the last level when everything is done. */
    fun nextUnfinished(levels: List<Level>): Int =
        levels.indexOfFirst { starsFor(it.id) == 0 }.let { if (it < 0) levels.lastIndex else it }.coerceAtLeast(0)
}

class ProgressRepository(private val store: DataStore<Preferences>) {
    private val soundKey = booleanPreferencesKey("sound_on")
    private val motionKey = booleanPreferencesKey("reduce_motion")
    private val highestKey = intPreferencesKey("highest_unlocked")
    private fun starKey(id: Int) = intPreferencesKey("stars_$id")

    val progress: Flow<Progress> = store.data.map { p ->
        val stars = HashMap<Int, Int>()
        for ((k, v) in p.asMap()) {
            if (k.name.startsWith("stars_") && v is Int) k.name.removePrefix("stars_").toIntOrNull()?.let { stars[it] = v }
        }
        Progress(stars, p[highestKey] ?: 1, p[soundKey] ?: true, p[motionKey] ?: false)
    }

    /** Stores the best star count; [nextLevelNumber] is the 1-based position that this win unlocks. */
    suspend fun recordWin(levelId: Int, stars: Int, nextLevelNumber: Int) {
        store.edit { p ->
            val key = starKey(levelId)
            if ((p[key] ?: 0) < stars) p[key] = stars
            if ((p[highestKey] ?: 1) < nextLevelNumber) p[highestKey] = nextLevelNumber
        }
    }

    suspend fun setSound(on: Boolean) { store.edit { it[soundKey] = on } }
    suspend fun setReduceMotion(on: Boolean) { store.edit { it[motionKey] = on } }
}
