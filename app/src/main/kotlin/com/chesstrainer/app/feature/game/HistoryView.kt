package com.chesstrainer.app.feature.game

import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.position.Position

/** A step through the move history, as on the arrow buttons. */
enum class HistoryStep { FIRST, BACK, FORWARD, LAST }

/**
 * Which point of a game is on screen. [ply] null means "live": always follow the latest move.
 * Pure value logic, shared by every screen that shows a game.
 */
data class HistoryView(val ply: Int? = null) {

    init {
        require(ply == null || ply >= 0) { "ply must be >= 0" }
    }

    /** Ply shown for a game with [totalPly] moves; clamped so a shorter game never breaks it. */
    fun shownPly(totalPly: Int): Int = ply?.coerceAtMost(totalPly) ?: totalPly

    fun isLive(totalPly: Int): Boolean = shownPly(totalPly) == totalPly

    fun step(step: HistoryStep, totalPly: Int): HistoryView = when (step) {
        HistoryStep.FIRST -> goTo(0, totalPly)
        HistoryStep.BACK -> goTo(shownPly(totalPly) - 1, totalPly)
        HistoryStep.FORWARD -> goTo(shownPly(totalPly) + 1, totalPly)
        HistoryStep.LAST -> LIVE
    }

    /** Shows [target] ply; reaching the end switches back to live. */
    fun goTo(target: Int, totalPly: Int): HistoryView {
        val clamped = target.coerceIn(0, totalPly)
        return if (clamped == totalPly) LIVE else HistoryView(clamped)
    }

    companion object {
        val LIVE = HistoryView()
    }
}

/** The position, last move and ply that [view] puts on screen for this game. */
data class ShownPosition(val position: Position, val lastMove: Move?, val ply: Int, val isLive: Boolean)

fun Game.shownAt(view: HistoryView): ShownPosition {
    val shown = view.shownPly(ply)
    return ShownPosition(positionAt(shown), moves.getOrNull(shown - 1), shown, isLive = shown == ply)
}

/** Takes moves back until the game ends at [targetPly]; used to play on from an earlier position. */
fun Game.truncatedTo(targetPly: Int): Game {
    var result = this
    while (result.ply > targetPly.coerceAtLeast(0)) result = result.undo()
    return result
}
