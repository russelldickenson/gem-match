package com.gemmatch.game.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import com.gemmatch.GemMatchApp
import com.gemmatch.ui.CartoonGlyph
import com.gemmatch.ui.CartoonText
import com.gemmatch.ui.GemButton
import com.gemmatch.ui.PlayButton
import com.gemmatch.ui.theme.GemColors

/** Every tutorial tip again, one page at a time, so a missed one can be read whenever. */
@Composable
fun HowToPlayDialog(reduceMotion: Boolean, onDismiss: () -> Unit) {
    val art = (LocalContext.current.applicationContext as GemMatchApp).art
    val tips = Tip.entries
    var page by remember { mutableIntStateOf(0) }
    val tip = tips[page]
    val last = page == tips.lastIndex
    GameDialogFrame(
        onDismiss = onDismiss, reduceMotion = reduceMotion,
        hero = { TipHero(tip, art) },
    ) {
        CartoonText(tip.title, 32.sp)
        Text(
            "${page + 1} of ${tips.size}", Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.labelSmall,
        )
        TipText(tip)
        PlayButton(
            { if (last) onDismiss() else page++ }, label = if (last) "DONE" else "NEXT",
            glyph = CartoonGlyph.Next, chevron = !last,
        )
        if (page > 0) GemButton("Back", { page-- }, CartoonGlyph.Back, Modifier.fillMaxWidth(), primary = false)
    }
}
