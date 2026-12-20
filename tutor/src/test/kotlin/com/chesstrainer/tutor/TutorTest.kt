package com.chesstrainer.tutor

import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.position.Position
import com.chesstrainer.engine.ChessEngine
import com.chesstrainer.engine.EngineLine
import com.chesstrainer.engine.EngineScore
import com.chesstrainer.engine.SearchLimit
import com.chesstrainer.engine.SearchResult
import com.chesstrainer.lessons.LessonCatalog
import com.chesstrainer.review.GameReview
import com.chesstrainer.review.MoveClass
import com.chesstrainer.review.MoveReview
import com.chesstrainer.review.PositionEval
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class TutorTest {

    private fun move(uci: String) = requireNotNull(Move.parseUci(uci))

    /** White could fork king and rook with Nc7+, but played Ke2 and lost the knight. */
    private val start = Position.fromFen("r3k3/8/8/1N6/8/8/8/4K3 w - - 0 1")
    private val game = Game.new(start).play(move("e1e2"))

    private fun review(moveClass: MoveClass = MoveClass.BLUNDER, best: Move? = move("b5c7")) = GameReview(
        evals = listOf(PositionEval(EngineScore.Centipawns(500)), PositionEval(EngineScore.Centipawns(200))),
        moves = listOf(
            MoveReview(1, Color.WHITE, move("e1e2"), "Ke2", moveClass, 20.0, 0.9, 0.3, best, "Nc7+"),
        ),
        opening = null,
    )

    /** Answers from a table of FEN to line; positions not in the table get no line. */
    private class ScriptedEngine(private val lines: Map<String, Pair<List<Move>, EngineScore>>) : ChessEngine {
        override suspend fun newGame() = Unit

        override suspend fun search(position: Position, limit: SearchLimit): SearchResult {
            val (moves, score) = lines[position.toFen()] ?: return SearchResult(null, emptyList())
            return SearchResult(moves.first(), listOf(EngineLine(1, limit.depth ?: 1, score, moves)))
        }

        override fun close() = Unit
    }

    private val engine = ScriptedEngine(
        mapOf(
            start.toFen() to (listOf(move("b5c7"), move("e8d7"), move("c7a8")) to EngineScore.Centipawns(500)),
            game.position.toFen() to (listOf(move("a8a5"), move("e2d3"), move("a5b5")) to EngineScore.Centipawns(300)),
        ),
    )

    @Test
    fun findsTheMissedForkAndWhatTheMoveAllowed() = runTest {
        val moments = TutorAnalyzer(engine).analyse(game, review(), Color.WHITE)
        val moment = moments.single()
        assertEquals(Motif.FORK, moment.missed.motif)
        assertEquals(listOf("Nc7+", "Kd7", "Nxa8"), moment.best.san)
        assertEquals(Motif.WINS_MATERIAL, assertNotNull(moment.punished).motif)

        val notes = CoachScript.notesFor(moment)
        assertEquals("Move 1: you missed a fork", notes.headline)
        assertEquals("Nc7+ was much stronger: Nc7+ forks the king on e8 and rook on a8.", notes.betterIdea)
        assertTrue(notes.whatWentWrong.startsWith("After Ke2, your opponent wins about 3 pawns"), notes.whatWentWrong)
        assertEquals("forks", notes.guide.lessonId)
        assertEquals(false, notes.guideFromOpponent)
    }

    @Test
    fun opponentsTacticIsTheLessonWhenNothingWasMissed() {
        val quiet = MotifHit(Motif.POSITIONAL)
        val fork = MotifHit(Motif.FORK)
        val line = EngineLineSan.of(start, listOf(move("b5c7")))
        val moment = TutorMoment(review().moves.single(), start, line, quiet, line, fork)
        val notes = CoachScript.notesFor(moment)
        assertEquals(Motif.FORK, notes.guide.motif)
        assertTrue(notes.guideFromOpponent)
        assertEquals("Move 1: this allowed a fork", notes.headline)
    }

    @Test
    fun onlyThePlayersSeriousErrorsAreKeyMoments() {
        assertEquals(1, KeyMoments.pick(review(), Color.WHITE).size)
        assertEquals(0, KeyMoments.pick(review(), Color.BLACK).size)
        assertEquals(0, KeyMoments.pick(review(MoveClass.GOOD), Color.WHITE).size)
        assertEquals(0, KeyMoments.pick(review(best = null), Color.WHITE).size)
    }

    @Test
    fun summaryCountsPatterns() {
        val line = EngineLineSan.of(start, listOf(move("b5c7")))
        val moment = TutorMoment(review().moves.single(), start, line, MotifHit(Motif.FORK), line, null)
        val summary = CoachScript.summary(listOf(moment, moment))
        assertEquals(Motif.FORK, summary.single().guide.motif)
        assertEquals(2, summary.single().count)
    }

    @Test
    fun everyLessonLinkExists() {
        Motif.entries.mapNotNull { PatternGuide.of(it).lessonId }.forEach { id ->
            assertNotNull(LessonCatalog.byId(id), "No lesson '$id'")
        }
    }
}
