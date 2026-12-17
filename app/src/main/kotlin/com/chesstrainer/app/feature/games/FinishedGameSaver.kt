package com.chesstrainer.app.feature.games

import com.chesstrainer.core.game.Game
import com.chesstrainer.gamestore.GameInfo

/** Saves a finished game for later review; returns its id, or null when saving failed. */
fun interface FinishedGameSaver {
    suspend fun save(game: Game, info: GameInfo, termination: String): String?

    companion object {
        /** Saves nothing; for previews and tests. */
        val NONE = FinishedGameSaver { _, _, _ -> null }
    }
}
