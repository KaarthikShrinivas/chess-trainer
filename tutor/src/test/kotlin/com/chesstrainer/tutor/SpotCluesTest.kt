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
    fun replyCheckKeepsOnlyFactsFromTheBrief() {
        val previous = Position.fromFen("4k3/8/2n5/8/1b6/8/8/1R5K b - - 0 1")
        val last = LastMove(move("c6e5"), "Ne5", previous)
        val moment = moment(previous.play(last.move), "h1g1", listOf("b1b4"), MotifHit(Motif.FREE_PIECE), last)
        val brief = CoachBrief.of(moment, CoachScript.notesFor(moment), SpotClues.of(moment))
        val good = "Kg1 let the bishop go. After Ne5 the bishop on b4 had no guard, so Rxb4 simply wins it. " +
            "Next time, ask what each move stops guarding."
        assertNotNull(CoachReplyCheck.accept("<think>hmm</think>\n**$good**", brief))
        assertNull(CoachReplyCheck.accept(good.replace("Rxb4", "Qh5"), brief), "invented move")
        assertNull(CoachReplyCheck.accept(good.replace("b4 had", "g7 had"), brief), "invented square")
        assertNull(CoachReplyCheck.accept("Rxb4.", brief), "too short")
        assertEquals(Color.WHITE, moment.review.color)
    }
}
