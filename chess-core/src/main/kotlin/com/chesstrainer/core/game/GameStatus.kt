package com.chesstrainer.core.game

import com.chesstrainer.core.model.Color

/** Why a game is over, or [ONGOING]. */
enum class GameStatus {
    ONGOING,
    CHECKMATE,
    STALEMATE,
    INSUFFICIENT_MATERIAL,
    FIFTY_MOVE_RULE,
    THREEFOLD_REPETITION,
    RESIGNATION,
    TIMEOUT,
    DRAW_AGREED,
}

/** Game result with its PGN token. */
enum class GameResult(val pgnToken: String) {
    WHITE_WINS("1-0"),
    BLACK_WINS("0-1"),
    DRAW("1/2-1/2"),
    UNKNOWN("*");

    companion object {
        fun fromPgnToken(token: String): GameResult? = entries.firstOrNull { it.pgnToken == token }

        fun winFor(color: Color): GameResult = if (color == Color.WHITE) WHITE_WINS else BLACK_WINS
    }
}
