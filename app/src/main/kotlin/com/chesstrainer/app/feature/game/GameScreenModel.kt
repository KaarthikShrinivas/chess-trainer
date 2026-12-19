package com.chesstrainer.app.feature.game

import androidx.compose.ui.graphics.vector.ImageVector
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

/**
 * A button in the bar under the board. With [confirmText], tapping first asks "are you sure"
 * (used for Resign, so a stray tap can't lose the game).
 */
data class GameAction(
    val label: String,
    val icon: ImageVector,
    val enabled: Boolean = true,
    val confirmText: String? = null,
    val onClick: () -> Unit,
)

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
    /** Result card shown over the board when the game has just ended; null otherwise. */
    val gameOver: GameOverInfo? = null,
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

/** Result card for a finished game from [user]'s side; null while the game is still on. */
fun gameOverInfo(game: Game, user: Color, actions: List<GameAction>): GameOverInfo? {
    if (!game.isOver) return null
    val (title, tone) = when (game.result) {
        GameResult.winFor(user) -> "You won!" to GameOverTone.WIN
        GameResult.winFor(user.opposite) -> "You lost" to GameOverTone.LOSS
        else -> "Draw" to GameOverTone.DRAW
    }
    return GameOverInfo(title, reasonText(game.status), tone, actions, gameKey = System.identityHashCode(game))
}

/** How a game ended, to follow a result: "by checkmate", "on time". */
fun reasonText(status: GameStatus): String = when (status) {
    GameStatus.CHECKMATE -> "by checkmate"
    GameStatus.RESIGNATION -> "by resignation"
    GameStatus.TIMEOUT -> "on time"
    GameStatus.STALEMATE -> "by stalemate"
    GameStatus.INSUFFICIENT_MATERIAL -> "by insufficient material"
    GameStatus.FIFTY_MOVE_RULE -> "by the 50-move rule"
    GameStatus.THREEFOLD_REPETITION -> "by repetition"
    GameStatus.DRAW_AGREED -> "by agreement"
    GameStatus.ONGOING -> ""
}
