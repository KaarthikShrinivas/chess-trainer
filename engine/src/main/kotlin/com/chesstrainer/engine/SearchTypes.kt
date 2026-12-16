package com.chesstrainer.engine

import com.chesstrainer.core.model.Move

/** How long the engine may search. At least one limit must be set. */
data class SearchLimit(
    val depth: Int? = null,
    val moveTimeMs: Long? = null,
    val nodes: Long? = null,
    val multiPv: Int = 1,
) {
    init {
        require(depth != null || moveTimeMs != null || nodes != null) { "SearchLimit needs depth, time or nodes" }
        require(depth == null || depth in 1..MAX_DEPTH) { "Depth out of range: $depth" }
        require(moveTimeMs == null || moveTimeMs > 0) { "Move time must be positive" }
        require(nodes == null || nodes > 0) { "Nodes must be positive" }
        require(multiPv in 1..MAX_MULTI_PV) { "MultiPV out of range: $multiPv" }
    }

    companion object {
        const val MAX_DEPTH = 60
        const val MAX_MULTI_PV = 20
    }
}

/** One principal variation: its rank (1 = best), depth, score and moves. */
data class EngineLine(
    val rank: Int,
    val depth: Int,
    val score: EngineScore,
    val moves: List<Move>,
) {
    val firstMove: Move? get() = moves.firstOrNull()
}

/** Final result of a search. [lines] is ordered best first; [bestMove] is null when there are no legal moves. */
data class SearchResult(
    val bestMove: Move?,
    val lines: List<EngineLine>,
)

/** Identity reported by the engine during the UCI handshake. */
data class EngineInfo(val name: String, val author: String)
