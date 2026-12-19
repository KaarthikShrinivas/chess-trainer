package com.chesstrainer.lessons

import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.position.Position
import com.chesstrainer.engine.EngineScore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class PlayOutJudgeTest {

    private fun game(fen: String, vararg uci: String): Game =
        uci.fold(Game.new(Position.fromFen(fen))) { g, m -> g.play(Move.parseUci(m)!!) }

    @Test
    fun checkmatePasses() {
        val mated = game("k7/8/1K6/8/8/8/7Q/8 w - - 0 1", "h2h8")
        assertIs<PlayOutVerdict.Passed>(PlayOutJudge.afterUserMove(PlayGoal.Checkmate(5), mated, Color.WHITE, null))
    }

    @Test
    fun stalemateFailsAWinButPassesAHold() {
        val stalemate = game("k7/8/1K6/8/8/8/2Q5/8 w - - 0 1", "c2c7")
        assertIs<PlayOutVerdict.Failed>(PlayOutJudge.afterUserMove(PlayGoal.Checkmate(5), stalemate, Color.WHITE, null))
        assertIs<PlayOutVerdict.Passed>(PlayOutJudge.afterOpponentMove(PlayGoal.Hold(5), stalemate, Color.BLACK))
    }

    @Test
    fun losingTheAdvantageFailsAndRunningOutOfMovesFails() {
        val oneMove = game("8/8/8/3k4/8/8/7Q/4K3 w - - 0 1", "e1d2")
        val goal = PlayGoal.Checkmate(maxUserMoves = 2)
        assertIs<PlayOutVerdict.Failed>(
            PlayOutJudge.afterUserMove(goal, oneMove, Color.WHITE, EngineScore.Centipawns(0)),
        )
        assertEquals(
            PlayOutVerdict.Ongoing,
            PlayOutJudge.afterUserMove(goal, oneMove, Color.WHITE, EngineScore.Mate(8)),
        )
        val twoMoves = game("8/8/8/3k4/8/8/7Q/4K3 w - - 0 1", "e1d2", "d5e4", "d2e2")
        assertIs<PlayOutVerdict.Failed>(PlayOutJudge.afterUserMove(goal, twoMoves, Color.WHITE, EngineScore.Mate(7)))
    }

    @Test
    fun promotionPassesOnlyWhileStillWinning() {
        val promoted = game("8/3P4/8/8/8/8/k7/4K3 w - - 0 1", "d7d8q")
        val goal = PlayGoal.Promote(10)
        assertIs<PlayOutVerdict.Passed>(PlayOutJudge.afterUserMove(goal, promoted, Color.WHITE, EngineScore.Mate(9)))
        assertIs<PlayOutVerdict.Failed>(
            PlayOutJudge.afterUserMove(goal, promoted, Color.WHITE, EngineScore.Centipawns(0)),
        )
    }

    @Test
    fun holdPassesAfterEnoughMovesAndFailsWhenLost() {
        val fen = "4k3/8/r7/4K3/4P3/8/8/7R b - - 0 1"
        val oneMove = game(fen, "a6a3")
        assertEquals(
            PlayOutVerdict.Ongoing,
            PlayOutJudge.afterUserMove(PlayGoal.Hold(2), oneMove, Color.BLACK, EngineScore.Centipawns(0)),
        )
        assertIs<PlayOutVerdict.Passed>(
            PlayOutJudge.afterUserMove(PlayGoal.Hold(1), oneMove, Color.BLACK, EngineScore.Centipawns(0)),
        )
        assertIs<PlayOutVerdict.Failed>(
            PlayOutJudge.afterUserMove(PlayGoal.Hold(5), oneMove, Color.BLACK, EngineScore.Centipawns(-900)),
        )
    }

    @Test
    fun countsOnlyTheUsersMoves() {
        assertEquals(
            2,
            PlayOutJudge.userMoves(game("4k3/8/r7/4K3/4P3/8/8/7R b - - 0 1", "a6a3", "h1h7", "a3a1"), Color.BLACK),
        )
        assertEquals(1, PlayOutJudge.userMoves(game("4k3/8/r7/4K3/4P3/8/8/7R b - - 0 1", "a6a3", "h1h7"), Color.BLACK))
    }
}
