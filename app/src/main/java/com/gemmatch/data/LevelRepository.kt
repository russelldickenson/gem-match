package com.gemmatch.data

import android.content.Context
import android.util.Log
import com.gemmatch.game.model.Level
import com.gemmatch.game.model.LevelParser

class LevelRepository(context: Context) {
    val levels: List<Level>

    /** Friendly messages for level files that were skipped. */
    val errors: List<String>

    init {
        val ok = ArrayList<Level>()
        val bad = ArrayList<String>()
        val assets = context.assets
        val names = try {
            assets.list("levels").orEmpty().filter { it.endsWith(".json") }.sorted()
        } catch (e: Exception) {
            emptyList()
        }
        for (name in names) {
            try {
                val text = assets.open("levels/$name").bufferedReader().use { it.readText() }
                LevelParser.parse(text).fold(
                    onSuccess = { ok += it },
                    onFailure = {
                        Log.w("LevelRepository", "Skipping $name: ${it.message}")
                        bad += "Could not load $name (${it.message}). Skipped."
                    },
                )
            } catch (e: Exception) {
                bad += "Could not read $name. Skipped."
            }
        }
        levels = ok.sortedBy { it.id }
        errors = bad
    }
}
