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

    /** The bot's move, or null when the game is already over in [position]. */
    suspend fun chooseMove(position: Position, profile: BotProfile): Move? {
        if (position.legalMoves().isEmpty()) return null
        val strength = profile.strength
        val result = engine.search(position, SearchLimit(depth = strength.depth, multiPv = strength.candidates))
        return selector.select(position, result.lines, profile)
    }
}
