package com.gemmatch.game.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gemmatch.game.model.GemType
import com.gemmatch.game.model.Special
import com.gemmatch.ui.CartoonGlyph
import com.gemmatch.ui.CartoonText
import com.gemmatch.ui.LocalGemPainter
import com.gemmatch.ui.PlayButton

/** One-time explanations. [id] is what gets stored once the player has seen it. */
enum class Tip(val id: String, val title: String, val text: String) {
    Match("match", "Match gems", "Swap two neighbouring gems to line up 3 or more of the same kind. Reach the goals before you run out of moves."),
    Rocks("rocks", "Rocks", "Rocks block the board and gems can't fall through them. Match gems next to a rock to chip it away. Big rocks take several hits."),
    Ice("ice", "Ice", "Ice sits under the tiles. Clear the tile on top to crack it. Thick ice takes two hits."),
    LineGem("line_gem", "Line gem", "Matching 4 in a row makes a line gem. Match it to clear its whole row or column."),
    Tnt("tnt", "TNT", "Matching gems in an L or T shape makes TNT. Match it to blast everything around it."),
    ColourBomb("colour_bomb", "Colour bomb", "Matching 5 in a row makes a colour bomb. Swap it with any gem to clear every gem of that colour."),
    Boosters(
        "boosters", "Boosters",
        "Hammer: tap it, then tap any tile to smash it. Shuffle: mixes up the board. Neither costs a move. You can hold up to 3 of each, and earn more every few levels.",
    ),
}

@Composable
internal fun TipContent(tip: Tip, onDismiss: () -> Unit) {
    CartoonText(tip.title, 34.sp)
    Text(
        tip.text, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, lineHeight = 23.sp,
    )
    PlayButton(onDismiss, label = "GOT IT", widthFraction = 1f, glyph = CartoonGlyph.Next, fontSize = 24.sp)
}

/** A small illustration for each tip, drawn from the same pieces the board uses. */
@Composable
internal fun TipHero(tip: Tip, art: GemArt, modifier: Modifier = Modifier) {
    val painter = LocalGemPainter.current
    Canvas(modifier.size(220.dp, 96.dp)) {
        val cy = size.height / 2f
        val d = size.height * 0.62f
        fun at(f: Float) = size.width * f
        when (tip) {
            Tip.Match -> {
                painter.drawGem(this, GemType.RUBY, Special.NONE, at(0.2f), cy, d, 1f, 1f)
                painter.drawGem(this, GemType.RUBY, Special.NONE, at(0.4f), cy, d, 1f, 1f)
                painter.drawGem(this, GemType.RUBY, Special.NONE, at(0.6f), cy, d, 1f, 1f)
                painter.drawGem(this, GemType.EMERALD, Special.NONE, at(0.8f), cy, d, 1f, 1f)
            }
            Tip.Rocks -> {
                painter.drawRock(this, 2, at(0.3f), cy, d * 1.2f, 1f, 1f)
                painter.drawGem(this, GemType.SAPPHIRE, Special.NONE, at(0.55f), cy, d, 1f, 1f)
                painter.drawGem(this, GemType.SAPPHIRE, Special.NONE, at(0.72f), cy, d, 1f, 1f)
            }
            Tip.Ice -> {
                drawIceTile(2, at(0.36f), cy, d * 1.25f)
                painter.drawGem(this, GemType.CITRINE, Special.NONE, at(0.36f), cy, d, 1f, 1f)
                drawIceTile(1, at(0.64f), cy, d * 1.25f)
                painter.drawGem(this, GemType.AMETHYST, Special.NONE, at(0.64f), cy, d, 1f, 1f)
            }
            Tip.LineGem -> {
                painter.drawGem(this, GemType.EMERALD, Special.LINE_H, at(0.3f), cy, d * 1.2f, 1f, 1f)
                painter.drawGem(this, GemType.RUBY, Special.LINE_V, at(0.7f), cy, d * 1.2f, 1f, 1f)
            }
            Tip.Tnt -> painter.drawGem(this, GemType.OPAL, Special.TNT, at(0.5f), cy, d * 1.4f, 1f, 1f)
            Tip.ColourBomb -> painter.drawBomb(this, at(0.5f), cy, d * 1.4f, 1f, 1f)
            Tip.Boosters -> {
                drawBoosterImage(art.boosterHammer, at(0.3f), cy, d * 1.4f)
                drawBoosterImage(art.boosterShuffle, at(0.7f), cy, d * 1.4f)
            }
        }
    }
}

private fun DrawScope.drawBoosterImage(bmp: androidx.compose.ui.graphics.ImageBitmap?, cx: Float, cy: Float, side: Float) {
    if (bmp == null) return
    drawImage(
        bmp, srcSize = IntSize(bmp.width, bmp.height),
        dstOffset = androidx.compose.ui.unit.IntOffset((cx - side / 2).toInt(), (cy - side / 2).toInt()), dstSize = IntSize(side.toInt(), side.toInt()),
    )
}
