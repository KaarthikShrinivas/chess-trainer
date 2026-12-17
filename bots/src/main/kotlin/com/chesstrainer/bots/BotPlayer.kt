package com.chesstrainer.bots

import com.chesstrainer.core.model.Move
import com.chesstrainer.core.position.Position
import com.chesstrainer.engine.ChessEngine
import com.chesstrainer.engine.SearchLimit

/** Asks the engine for candidate moves and lets the bot's personality choose one. */
class BotPlayer(
    private val engine: ChessEngine,
    private val selector: BotMoveSelector = BotMoveSelector(),
) {
    suspend fun newGame() = engine.newGame()

    /**
     * The bot's move, or null when the game is already over in [position].
     *
     * @param maxThinkMs optional cap on search time, used in timed games so the bot never
     *   spends more than a fair share of its clock. The bot's depth limit still applies.
     */
    suspend fun chooseMove(position: Position, profile: BotProfile, maxThinkMs: Long? = null): Move? {
        if (position.legalMoves().isEmpty()) return null
        require(maxThinkMs == null || maxThinkMs > 0) { "maxThinkMs must be positive" }
        val strength = profile.strength
        val limit = SearchLimit(depth = strength.depth, moveTimeMs = maxThinkMs, multiPv = strength.candidates)
        val result = engine.search(position, limit)
        return selector.select(position, result.lines, profile)
    }
}
