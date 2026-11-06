package com.gemmatch.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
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
    val hammers: Int = STARTING_BOOSTERS,
    val shuffles: Int = STARTING_BOOSTERS,
    /** Ids of tutorial tips the player has already seen. */
    val tipsSeen: Set<String> = emptySet(),
) {
    fun starsFor(levelId: Int) = stars[levelId] ?: 0

    /** A level unlocks when the previous level in the list has been won. */
    fun isUnlocked(levels: List<Level>, index: Int) = index == 0 || starsFor(levels[index - 1].id) > 0

    /** Index of the first unfinished level, or the last level when everything is done. */
    fun nextUnfinished(levels: List<Level>): Int =
        levels.indexOfFirst { starsFor(it.id) == 0 }.let { if (it < 0) levels.lastIndex else it }.coerceAtLeast(0)
}

const val STARTING_BOOSTERS = 0
/** Most of each booster a player can hold. */
const val MAX_BOOSTERS = 3

/** Boosters appear from this level on. The first win of level 10 hands out [INTRO_GIFT] of each so level 11 starts with one. */
const val BOOSTERS_FROM_LEVEL = 11
const val INTRO_GIFT = 1

/** After the intro gift, a booster is earned on the first win of every Nth level (alternating hammer, shuffle). */
const val EARN_EVERY = 3

enum class Booster { Hammer, Shuffle }

/** Boosters granted by a win, for the win dialog. */
data class BoosterReward(val hammers: Int, val shuffles: Int, val intro: Boolean = false)

class ProgressRepository(private val store: DataStore<Preferences>) {
    private val tipsKey = stringSetPreferencesKey("tips_seen")
    private val introKey = booleanPreferencesKey("boosters_intro_given")
    private val hammerKey = intPreferencesKey("boosters_hammer")
    private val shuffleKey = intPreferencesKey("boosters_shuffle")
    private fun boosterKey(b: Booster) = if (b == Booster.Hammer) hammerKey else shuffleKey

    private val soundKey = booleanPreferencesKey("sound_on")
    private val motionKey = booleanPreferencesKey("reduce_motion")
    private val highestKey = intPreferencesKey("highest_unlocked")
    private fun starKey(id: Int) = intPreferencesKey("stars_$id")

    val progress: Flow<Progress> = store.data.map { p ->
        val stars = HashMap<Int, Int>()
        for ((k, v) in p.asMap()) {
            if (k.name.startsWith("stars_") && v is Int) k.name.removePrefix("stars_").toIntOrNull()?.let { stars[it] = v }
        }
        Progress(
            stars, p[highestKey] ?: 1, p[soundKey] ?: true, p[motionKey] ?: false,
            (p[hammerKey] ?: STARTING_BOOSTERS).coerceAtMost(MAX_BOOSTERS), (p[shuffleKey] ?: STARTING_BOOSTERS).coerceAtMost(MAX_BOOSTERS),
            p[tipsKey] ?: emptySet(),
        )
    }

    /**
     * Stores the best star count; [nextLevelNumber] is the 1-based position that this win unlocks.
     * Boosters: the first win of level 10 (or the first win at 10+ for older saves) gives [INTRO_GIFT] of each;
     * after that the first win of every third level (12, 15, 18, ...) earns one, alternating hammer and shuffle. Stock is capped at [MAX_BOOSTERS].
     */
    suspend fun recordWin(levelId: Int, stars: Int, nextLevelNumber: Int): BoosterReward? {
        var reward: BoosterReward? = null
        store.edit { p ->
            val key = starKey(levelId)
            val firstWin = (p[key] ?: 0) == 0
            if (levelId >= BOOSTERS_FROM_LEVEL - 1 && p[introKey] != true) {
                p[introKey] = true
                p[hammerKey] = ((p[hammerKey] ?: STARTING_BOOSTERS).coerceAtMost(MAX_BOOSTERS) + INTRO_GIFT).coerceAtMost(MAX_BOOSTERS)
                p[shuffleKey] = ((p[shuffleKey] ?: STARTING_BOOSTERS).coerceAtMost(MAX_BOOSTERS) + INTRO_GIFT).coerceAtMost(MAX_BOOSTERS)
                reward = BoosterReward(INTRO_GIFT, INTRO_GIFT, intro = true)
            } else if (firstWin && levelId >= BOOSTERS_FROM_LEVEL && levelId % EARN_EVERY == 0) {
                val b = if ((levelId / EARN_EVERY) % 2 == 0) Booster.Hammer else Booster.Shuffle
                val bk = boosterKey(b)
                val have = (p[bk] ?: STARTING_BOOSTERS).coerceAtMost(MAX_BOOSTERS)
                if (have < MAX_BOOSTERS) {
                    p[bk] = have + 1
                    reward = if (b == Booster.Hammer) BoosterReward(1, 0) else BoosterReward(0, 1)
                }
            }
            if ((p[key] ?: 0) < stars) p[key] = stars
            if ((p[highestKey] ?: 1) < nextLevelNumber) p[highestKey] = nextLevelNumber
        }
        return reward
    }

    suspend fun markTipSeen(id: String) {
        store.edit { p -> p[tipsKey] = (p[tipsKey] ?: emptySet()) + id }
    }

    suspend fun useBooster(b: Booster) {
        store.edit { p ->
            val k = boosterKey(b)
            p[k] = ((p[k] ?: STARTING_BOOSTERS).coerceAtMost(MAX_BOOSTERS) - 1).coerceAtLeast(0)
        }
    }

    suspend fun setSound(on: Boolean) { store.edit { it[soundKey] = on } }
    suspend fun setReduceMotion(on: Boolean) { store.edit { it[motionKey] = on } }
}
