package com.chesstrainer.lessons

import com.chesstrainer.core.model.Move
import com.chesstrainer.core.position.Position
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FindMoveProgressTest {

    private fun move(uci: String) = Move.parseUci(uci)!!

    /** Greek gift: Bxh7+ Kxh7 Ng5+ Kg8, then Qh5 or Qd3. */
    private val greekGift = LessonStep.FindMove(
        start = Position.fromFen("rnbq1rk1/pppn1ppp/4p3/3pP3/1b1P4/2NB1N2/PPP2PPP/R1BQK2R w KQ - 0 7"),
        text = "",
        hint = "",
        solution = listOf(
            SolutionStep(setOf(move("d3h7")), move("g8h7")),
            SolutionStep(setOf(move("f3g5")), move("h7g8")),
            SolutionStep(linkedSetOf(move("d1h5"), move("d1d3")), null),
        ),
        success = "",
    )

    @Test
    fun wrongMoveIsRejectedAndChangesNothing() {
        val start = FindMoveProgress(greekGift)
        assertNull(start.submit(move("e1g1")))
        assertEquals(move("d3h7"), start.expectedMove)
    }

    @Test
    fun correctMovesAndRepliesWalkTheLine() {
        var progress = assertNotNull(FindMoveProgress(greekGift).submit(move("d3h7")))
        assertTrue(progress.replyDue)
        assertNull(progress.expectedMove)
        assertNull(progress.submit(move("f3g5")), "No user move while a reply is due")
        progress = progress.playReply()
        progress = assertNotNull(progress.submit(move("f3g5"))).playReply()
        assertFalse(progress.isComplete)
        progress = assertNotNull(progress.submit(move("d1d3")), "Alternative final move is accepted")
        assertTrue(progress.isComplete)
        assertEquals(5, progress.game.ply)
    }

    @Test
    fun illegalContentIsRejected() {
        assertFailsWith<IllegalArgumentException> {
            greekGift.copy(solution = listOf(SolutionStep(setOf(move("d3h6")), null)))
        }
        assertFailsWith<IllegalArgumentException> {
            SolutionStep(linkedSetOf(move("d3h7"), move("d1h5")), move("g8h7"))
        }
    }
}
