package com.chesstrainer.tutor

import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.notation.San
import com.chesstrainer.core.position.Position
import com.chesstrainer.review.MoveClass
import com.chesstrainer.review.MoveReview
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SpotCluesTest {

    private fun move(uci: String) = requireNotNull(Move.parseUci(uci))

    private fun moment(
        before: Position,
        played: String,
        best: List<String>,
        missed: MotifHit,
        last: LastMove? = null,
    ): TutorMoment {
        val playedMove = move(played)
        val review = MoveReview(
            ply = 2,
            color = before.sideToMove,
            move = playedMove,
            san = San.write(before, playedMove),
            moveClass = MoveClass.BLUNDER,
            accuracy = 0.0,
            winBefore = 0.8,
            winAfter = 0.4,
            bestMove = move(best.first()),
            bestSan = null,
        )
        return TutorMoment(
            review = review,
            before = before,
            best = EngineLineSan.of(before, best.map(::move)),
            missed = missed,
            reply = EngineLineSan.of(before.play(playedMove), emptyList()),
            punished = null,
            opponentLast = last,
        )
    }

    @Test
    fun namesTheDefenderThatJustWalkedAway() {
        // Black's knight on c6 guarded the bishop on b4, then went to e5: Rxb4 wins the bishop.
        val previous = Position.fromFen("4k3/8/2n5/8/1b6/8/8/1R5K b - - 0 1")
        val last = LastMove(move("c6e5"), "Ne5", previous)
        val before = previous.play(last.move)
        val hint = SpotClues.of(moment(before, "h1g1", listOf("b1b4"), MotifHit(Motif.FREE_PIECE), last))

        val first = hint.clues.first()
        assertTrue("Ne5" in first && "bishop on b4" in first, first)
        assertTrue(hint.clues.none { it.startsWith("Their bishop on b4 had no defender") }, "clue repeated")
    }

    @Test
    fun aQuietBestMoveGetsAKindOfMoveClue() {
        val start = Position.fromFen("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1")
        val hint = SpotClues.of(moment(start, "h2h4", listOf("e2e4"), MotifHit(Motif.POSITIONAL)))
        assertEquals(1, hint.clues.size)
        assertTrue("e4 is a quiet move" in hint.clues.first(), hint.clues.first())
        assertTrue(hint.habit.isNotBlank())
    }

    @Test
    fun trainingTeachesThenDrillsThenPlaysOut() {
        val previous = Position.fromFen("4k3/8/2n5/8/1b6/8/8/1R5K b - - 0 1")
        val last = LastMove(move("c6e5"), "Ne5", previous)
        val moment = moment(
            previous.play(last.move),
            "h1g1",
            listOf("b1b4", "e5c6", "b4b8"),
            MotifHit(Motif.FREE_PIECE),
            last,
        )
            .copy(bestScore = com.chesstrainer.engine.EngineScore.Centipawns(350))
        val lesson = TrainingBuilder.build("training-test", moment, otherMoments = listOf(moment))

        val kinds = lesson.steps.map { it::class.simpleName }
        assertEquals(listOf("Explain", "Explain", "Explain", "FindMove"), kinds.take(4), kinds.toString())
        val own = lesson.steps[3] as com.chesstrainer.lessons.LessonStep.FindMove
        assertEquals(listOf(move("b1b4"), move("b4b8")), own.solution.map { it.mainMove })
        assertEquals(move("e5c6"), own.solution.first().reply)
        assertTrue(
            lesson.steps.count { it is com.chesstrainer.lessons.LessonStep.FindMove } >= 2,
            "lesson drills added",
        )
        val playOut = lesson.steps.last() as com.chesstrainer.lessons.LessonStep.PlayOut
        assertEquals(com.chesstrainer.lessons.PlayGoal.KeepEdge(6, 175), playOut.goal)
        assertTrue("Loose piece" in (lesson.steps.first() as com.chesstrainer.lessons.LessonStep.Explain).text)
    }

    @Test
    fun everyGuideHasTheory() {
        val guides = Motif.entries.map(PatternGuide::of) + Plan.entries.map(PatternGuide::of)
        guides.forEach { assertTrue(it.id in TheoryLibrary.ids, "no theory for ${it.id}") }
    }
}
