package com.gemmatch.game.ui

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.gemmatch.game.model.GemType

/** Fraction of a cell left empty on each side so art never touches the cell edge. */
const val CELL_PADDING = 0.08f

/**
 * Bitmaps loaded once from res/drawable-nodpi by name. Any missing file is null and the painter
 * falls back to code-drawn placeholders, so nothing here can crash the game.
 */
class GemArt(context: Context) {
    val gems: Array<ImageBitmap?> = Array(GemType.entries.size) { load(context, "gem_${GemType.entries[it].id}") }
    val rockFull = load(context, "rock_full")
    val rockCracked = load(context, "rock_cracked")
    val rockBroken = load(context, "rock_broken")
    val boardBackground = load(context, "board_background")
    val gridPanel = load(context, "board_grid_panel")
    val sparkles: Array<ImageBitmap?> = Array(5) { load(context, "sparkle_$it") }
    val overlayLineH = load(context, "overlay_line_h")
    val overlayLineV = load(context, "overlay_line_v")
    val overlayColourBomb = load(context, "overlay_colour_bomb")
    val tnt = load(context, "tnt")
    val boosterHammer = load(context, "booster_hammer")
    val boosterShuffle = load(context, "booster_shuffle")

    val sparklesAvailable = sparkles.all { it != null }

    companion object {
        private fun load(context: Context, name: String): ImageBitmap? = try {
            @Suppress("DiscouragedApi")
            val id = context.resources.getIdentifier(name, "drawable", context.packageName)
            if (id == 0) null else {
                val opts = BitmapFactory.Options().apply { inScaled = false }
                BitmapFactory.decodeResource(context.resources, id, opts)?.asImageBitmap()
            }
        } catch (t: Throwable) {
            null
        }
    }
}
