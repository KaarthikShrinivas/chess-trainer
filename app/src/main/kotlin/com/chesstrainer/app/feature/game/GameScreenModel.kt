package com.chesstrainer.app.feature.game

import com.chesstrainer.core.game.Game
import com.chesstrainer.core.game.GameResult
import com.chesstrainer.core.game.GameStatus
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.position.Position

/** One player bar above or below the board. */
data class PlayerInfo(
    val name: String,
    val subtitle: String? = null,
    val isToMove: Boolean = false,
    val isThinking: Boolean = false,
    val clock: ClockDisplay? = null,
    val captured: CapturedInfo = CapturedInfo.NONE,
)

/** A button in the bar under the board. */
data class GameAction(val label: String, val enabled: Boolean = true, val onClick: () -> Unit)

/**
 * Everything [GameBoardLayout] draws. Screens build this from their own state.
 *
 * @property position the position on screen, which is an earlier one while browsing history.
 * @property moves every move of the game in SAN, so the list can be tapped to jump to a move.
 * @property shownPly how many moves are applied in [position]; equals moves.size when live.
 */
data class GameScreenModel(
    val position: Position,
    val orientation: Color,
    val input: MoveInputState,
    val lastMove: Move?,
    val moves: List<String>,
    val shownPly: Int,
    val statusText: String,
    val isOver: Boolean,
    val topPlayer: PlayerInfo,
    val bottomPlayer: PlayerInfo,
    val actions: List<GameAction>,
)

/** True when the latest position is on screen rather than an earlier one. */
val GameScreenModel.isLive: Boolean
    get() = shownPly == moves.size

/** Status shown while browsing, e.g. "Viewing move 12... e5 of 30". */
fun GameScreenModel.historyStatus(): String {
    if (shownPly == 0) return "Viewing the start position"
    val moveNumber = (shownPly + 1) / 2
    val dots = if (shownPly % 2 == 1) "." else "..."
    return "Viewing $moveNumber$dots ${moves[shownPly - 1]} (move $shownPly of ${moves.size})"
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

/** Short reason a game ended, saved with the game, e.g. "Checkmate". */
fun terminationLabel(status: GameStatus): String = when (status) {
    GameStatus.ONGOING -> "Unfinished"
    GameStatus.CHECKMATE -> "Checkmate"
    GameStatus.STALEMATE -> "Stalemate"
    GameStatus.INSUFFICIENT_MATERIAL -> "Insufficient material"
    GameStatus.FIFTY_MOVE_RULE -> "50-move rule"
    GameStatus.THREEFOLD_REPETITION -> "Repetition"
    GameStatus.RESIGNATION -> "Resignation"
    GameStatus.TIMEOUT -> "Time out"
    GameStatus.DRAW_AGREED -> "Draw agreed"
}
