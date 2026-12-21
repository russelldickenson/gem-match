package com.gemmatch.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool

enum class Sfx(val resName: String) {
    Swap("sfx_swap"), Invalid("sfx_invalid"), Clear("sfx_clear"), Special("sfx_special"),
    Hammer("sfx_hammer"), Ice("sfx_ice"), IceChip("sfx_ice_chip"), Shuffle("sfx_shuffle"),
    Line("sfx_line"), Tnt("sfx_tnt"), Bomb("sfx_bomb"),
    RockHit("sfx_rock_hit"), RockBreak("sfx_rock_break"), Win("sfx_win"), Lose("sfx_lose"), Tap("sfx_tap"),
}

/**
 * Plays short effects from res/raw by name (sfx_swap, sfx_clear, ...). Missing files are skipped silently,
 * so audio is optional. Uses the game stream so system volume applies.
 */
class SoundManager(context: Context) {
    var enabled = true

    private val pool: SoundPool? = try {
        SoundPool.Builder()
            .setMaxStreams(8)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            ).build()
    } catch (e: Throwable) { null }

    private val ids = HashMap<Sfx, Int>()

    init {
        val p = pool
        if (p != null) for (s in Sfx.entries) {
            @Suppress("DiscouragedApi")
            val res = context.resources.getIdentifier(s.resName, "raw", context.packageName)
            if (res != 0) try { ids[s] = p.load(context, res, 1) } catch (_: Throwable) {}
        }
    }

    /** [cascadeDepth] raises pitch for match clears. */
    fun play(sfx: Sfx, cascadeDepth: Int = 0) {
        if (!enabled) return
        val id = ids[sfx] ?: return
        val rate = (1f + 0.12f * cascadeDepth).coerceAtMost(2f)
        pool?.play(id, 1f, 1f, 1, 0, rate)
    }

    fun release() { pool?.release() }
}
