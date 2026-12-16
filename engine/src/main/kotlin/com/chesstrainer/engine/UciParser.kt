package com.chesstrainer.engine

import com.chesstrainer.core.model.Move

/** Parses UCI engine output lines. Unknown or malformed lines yield null. */
object UciParser {

    /** Parses an "info ..." line that carries a score and a pv; other info lines yield null. */
    fun parseInfo(line: String): EngineLine? {
        val tokens = line.trim().split(Regex("\\s+"))
        if (tokens.firstOrNull() != "info" || "pv" !in tokens) return null
        if ("lowerbound" in tokens || "upperbound" in tokens) return null

        val depth = intAfter(tokens, "depth") ?: return null
        val rank = intAfter(tokens, "multipv") ?: 1
        val score = parseScore(tokens) ?: return null
        val moves = tokens.drop(tokens.indexOf("pv") + 1).map { Move.parseUci(it) ?: return null }
        if (moves.isEmpty()) return null
        return EngineLine(rank, depth, score, moves)
    }

    /** Parses "bestmove e2e4 ponder e7e5". Returns null for "bestmove (none)" or bad input. */
    fun parseBestMove(line: String): Move? {
        val tokens = line.trim().split(Regex("\\s+"))
        if (tokens.firstOrNull() != "bestmove") return null
        return tokens.getOrNull(1)?.let(Move::parseUci)
    }

    fun isBestMove(line: String): Boolean = line.startsWith("bestmove")

    private fun parseScore(tokens: List<String>): EngineScore? {
        val index = tokens.indexOf("score")
        if (index < 0) return null
        val value = tokens.getOrNull(index + 2)?.toIntOrNull() ?: return null
        return when (tokens.getOrNull(index + 1)) {
            "cp" -> EngineScore.Centipawns(value)
            "mate" -> EngineScore.Mate(value)
            else -> null
        }
    }

    private fun intAfter(tokens: List<String>, key: String): Int? {
        val index = tokens.indexOf(key)
        return if (index >= 0) tokens.getOrNull(index + 1)?.toIntOrNull() else null
    }
}
