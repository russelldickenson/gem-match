package com.gemmatch.game.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class LevelFormatException(message: String) : Exception(message)

@Serializable
private data class GoalDto(val type: String, val gem: String? = null, val count: Int)

@Serializable
private data class LevelDto(
    val id: Int,
    val rows: Int = 8,
    val cols: Int = 8,
    val moves: Int,
    val gemTypes: List<String>,
    val goals: List<GoalDto>,
    val layout: List<String>? = null,
    val seed: Long? = null,
)

object LevelParser {
    private val json = Json { ignoreUnknownKeys = true }

    /** Parses and validates; returns failure with a friendly message, never throws. */
    fun parse(text: String): Result<Level> = try {
        Result.success(parseOrThrow(text))
    } catch (e: LevelFormatException) {
        Result.failure(e)
    } catch (e: Exception) {
        Result.failure(LevelFormatException("Level file is malformed"))
    }

    private fun parseOrThrow(text: String): Level {
        val dto = json.decodeFromString<LevelDto>(text)
        if (dto.rows !in 5..9 || dto.cols !in 5..9) throw LevelFormatException("Board size must be 5x5 to 9x9")
        if (dto.moves <= 0) throw LevelFormatException("Moves must be positive")
        val types = dto.gemTypes.map { GemType.fromId(it) ?: throw LevelFormatException("Unknown gem '$it'") }
        if (types.size !in 3..8 || types.toSet().size != types.size) throw LevelFormatException("Need 3 to 8 distinct gem types")
        val layout = dto.layout ?: List(dto.rows) { ".".repeat(dto.cols) }
        if (layout.size != dto.rows || layout.any { it.length != dto.cols }) throw LevelFormatException("Layout does not match size")
        if (layout.any { row -> row.any { it !in ".#rRS" } }) throw LevelFormatException("Layout has unknown symbol")
        val rocks = layout.sumOf { row -> row.count { it in "rRS" } }
        if (dto.goals.isEmpty()) throw LevelFormatException("Level has no goals")
        val goals = dto.goals.map { g ->
            if (g.count <= 0) throw LevelFormatException("Goal count must be positive")
            when (g.type) {
                "gem" -> {
                    val gem = GemType.fromId(g.gem ?: "") ?: throw LevelFormatException("Goal gem unknown")
                    if (gem !in types) throw LevelFormatException("Goal gem not in play")
                    Goal.Collect(gem, g.count)
                }
                "rock" -> {
                    if (g.count > rocks) throw LevelFormatException("Not enough rocks for goal")
                    Goal.BreakRocks(g.count)
                }
                else -> throw LevelFormatException("Unknown goal type '${g.type}'")
            }
        }
        return Level(dto.id, dto.rows, dto.cols, dto.moves, types, goals, layout, dto.seed)
    }
}
