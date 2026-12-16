package com.chesstrainer.app.feature.board

import com.chesstrainer.core.game.Game
import com.chesstrainer.core.game.GameResult
import com.chesstrainer.core.game.GameStatus
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.model.Square

/** A promotion waiting for the user to pick a piece. */
data class PendingPromotion(val from: Square, val to: Square)

/** Everything the board screen draws. */
data class BoardUiState(
    val game: Game = Game.new(),
    val selected: Square? = null,
    val legalTargets: Set<Square> = emptySet(),
    val pendingPromotion: PendingPromotion? = null,
    val orientation: Color = Color.WHITE,
) {
    val lastMove: Move?
        get() = game.moves.lastOrNull()

    val canUndo: Boolean
        get() = game.moves.isNotEmpty()

    /** Move list as "1. e4 e5" pairs for display. */
    val movePairs: List<String>
        get() = game.sanMoves.chunked(2).mapIndexed { index, pair ->
            "${index + 1}. ${pair.joinToString(" ")}"
        }

    val statusText: String
        get() = describeStatus(game)
}

/** Human-readable status line for a game. */
fun describeStatus(game: Game): String {
    val side = if (game.position.sideToMove == Color.WHITE) "White" else "Black"
    return when (game.status) {
        GameStatus.ONGOING -> if (game.position.isInCheck()) "$side to move, in check" else "$side to move"
        GameStatus.CHECKMATE -> "Checkmate. ${winnerText(game.result)}"
        GameStatus.STALEMATE -> "Draw by stalemate"
        GameStatus.INSUFFICIENT_MATERIAL -> "Draw, insufficient material"
        GameStatus.FIFTY_MOVE_RULE -> "Draw by the 50-move rule"
        GameStatus.THREEFOLD_REPETITION -> "Draw by repetition"
        GameStatus.RESIGNATION -> "Resigned. ${winnerText(game.result)}"
        GameStatus.TIMEOUT -> "Time out. ${winnerText(game.result)}"
        GameStatus.DRAW_AGREED -> "Draw agreed"
    }
}

private fun winnerText(result: GameResult): String = when (result) {
    GameResult.WHITE_WINS -> "White wins"
    GameResult.BLACK_WINS -> "Black wins"
    GameResult.DRAW -> "Draw"
    GameResult.UNKNOWN -> ""
}
