package com.chesstrainer.app.feature.games

import com.chesstrainer.core.game.GameResult
import com.chesstrainer.core.model.Color
import com.chesstrainer.gamestore.GameInfo
import com.chesstrainer.gamestore.StoredGame

/** Outcome of a saved game from the user's side. */
enum class Outcome(val label: String) {
    WON("Won"),
    LOST("Lost"),
    DRAW("Draw"),
    UNFINISHED("Unfinished"),
}

/** The name of the player [userColor] faced. */
fun GameInfo.opponentName(userColor: Color): String = if (userColor == Color.WHITE) black else white

/** "You beat Dax", "Dax won", "A draw with Dax"; both names when the user's side is unknown. */
fun StoredGame.resultTitle(): String {
    val color = info.userColor ?: return "${info.white} against ${info.black}"
    val opponent = info.opponentName(color)
    return when (outcome()) {
        Outcome.WON -> "You beat $opponent"
        Outcome.LOST -> "$opponent won"
        Outcome.DRAW -> "A draw with $opponent"
        Outcome.UNFINISHED -> "Against $opponent"
    }
}

fun StoredGame.outcome(): Outcome {
    val user = info.userColor
    return when {
        result == GameResult.DRAW -> Outcome.DRAW
        result == GameResult.UNKNOWN || user == null -> Outcome.UNFINISHED
        result == GameResult.winFor(user) -> Outcome.WON
        else -> Outcome.LOST
    }
}
