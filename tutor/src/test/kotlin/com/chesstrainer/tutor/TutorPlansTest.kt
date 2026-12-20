package com.chesstrainer.tutor

import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.position.Position
import com.chesstrainer.engine.EngineScore
import com.chesstrainer.review.MoveClass
import com.chesstrainer.review.MoveReview
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TutorPlansTest {

    private fun move(uci: String) = requireNotNull(Move.parseUci(uci))

    private fun plan(fen: String, best: String, threat: MotifHit? = null): Plan? =
        PlanFinder.find(Position.fromFen(fen), move(best), threat)?.plan

    @Test
    fun recognisesClassicPlans() {
        assertEquals(Plan.CASTLE, plan("r3k2r/pppqbppp/2n1bn2/3pp3/3PP3/2N1BN2/PPPQBPPP/R3K2R w KQkq - 6 8", "e1g1"))
        assertEquals(Plan.DEVELOP, plan("rnbqkbnr/pppp1ppp/8/4p3/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 2", "g1f3"))
        assertEquals(Plan.CENTER, plan("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1", "e2e4"))
        assertEquals(Plan.KING_ACTIVITY, plan("8/5k2/8/8/8/8/5K2/8 w - - 0 50", "f2e3"))
        assertEquals(Plan.PASSED_PAWN, plan("8/5k2/8/3P4/8/8/5K2/8 w - - 0 50", "d5d6"))
        assertEquals(Plan.OPEN_FILE, plan("6k1/pp3ppp/8/8/8/8/PP3PPP/R5K1 w - - 0 30", "a1d1"))
        assertEquals(Plan.OUTPOST, plan("r5k1/pp3ppp/3p4/4p3/1N2P3/8/PPP2PPP/6K1 w - - 0 25", "b4d5"))
    }

    @Test
    fun aThreatComesBeforeAnyPlan() {
        val threat = MotifHit(Motif.FORK)
        assertEquals(
            Plan.DEFEND_THREAT,
            plan("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1", "e2e4", threat),
        )
    }

    @Test
    fun noPlanForAnIllegalMove() {
        assertNull(plan("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1", "e2e5"))
    }

    @Test
    fun threatProbeHandsTheMoveToTheOpponent() {
        val probe = assertNotNull(ThreatProbe.positionFor(Position.fromFen("4k3/8/8/8/8/8/8/4K3 w - - 0 1")))
        assertEquals(Color.BLACK, probe.sideToMove)
        assertNull(
            ThreatProbe.positionFor(Position.fromFen("4k3/8/8/8/8/8/8/r3K3 w - - 0 1")),
            "No probe while in check",
        )
    }

    @Test
    fun coachNamesTheThreatThatWasIgnored() {
        // Black threatens Nc2+ forking king and rook; White plays a3 and the fork lands.
        val before = Position.fromFen("4k3/8/8/8/1n6/8/P7/R3K3 w - - 0 20")
        val review =
            MoveReview(1, Color.WHITE, move("a2a3"), "a3", MoveClass.BLUNDER, 0.0, 0.5, 0.1, move("e1d2"), "Kd2")
        val after = before.play(move("a2a3"))
        val forkLine = listOf(move("b4c2"), move("e1d2"), move("c2a1"))
        val threatStart = assertNotNull(ThreatProbe.positionFor(before))
        val moment = TutorMoment(
            review = review,
            before = before,
            best = EngineLineSan.of(before, listOf(move("e1d2"))),
            missed = MotifHit(Motif.POSITIONAL),
            reply = EngineLineSan.of(after, forkLine),
            punished = MotifFinder.find(after, forkLine, EngineScore.Centipawns(500)),
            threatLine = EngineLineSan.of(threatStart, forkLine),
            threat = MotifFinder.find(threatStart, forkLine, EngineScore.Centipawns(500)),
            plan = PlanAdvice(Plan.DEFEND_THREAT, requireNotNull(com.chesstrainer.core.model.Square.parse("d2"))),
        )
        val notes = CoachScript.notesFor(moment)
        assertTrue(notes.whatWentWrong.contains("already threatening"), notes.whatWentWrong)
        assertTrue(notes.betterIdea.startsWith("Kd2 deals with your opponent's threat"), notes.betterIdea)
        assertEquals("fork", notes.guide.id)
    }

    @Test
    fun summaryGroupsPlansById() {
        val before = Position.fromFen("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1")
        val review =
            MoveReview(1, Color.WHITE, move("a2a3"), "a3", MoveClass.MISTAKE, 0.0, 0.5, 0.4, move("e2e4"), "e4")
        val line = EngineLineSan.of(before, listOf(move("e2e4")))
        val quiet = MotifHit(Motif.POSITIONAL)
        val center = TutorMoment(
            review,
            before,
            line,
            quiet,
            line,
            null,
            plan = PlanAdvice(Plan.CENTER, line.moves.first().to),
        )
        val summary = CoachScript.summary(listOf(center, center))
        assertEquals("plan-center", summary.single().guide.id)
        assertEquals("Move 1: claim the centre", CoachScript.notesFor(center).headline)
    }
}
