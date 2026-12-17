package com.chesstrainer.app.feature.game

import com.chesstrainer.core.game.Game
import com.chesstrainer.core.position.Position
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HistoryViewTest {

    private val total = 4

    @Test
    fun stepsStayInRangeAndEndLive() {
        val live = HistoryView.LIVE
        assertEquals(3, live.step(HistoryStep.BACK, total).shownPly(total))
        assertEquals(0, live.step(HistoryStep.FIRST, total).step(HistoryStep.BACK, total).shownPly(total))
        assertEquals(HistoryView.LIVE, HistoryView(3).step(HistoryStep.FORWARD, total))
        assertEquals(HistoryView.LIVE, live.step(HistoryStep.FORWARD, total))
        assertEquals(HistoryView.LIVE, HistoryView(1).step(HistoryStep.LAST, total))
        assertEquals(HistoryView.LIVE, live.goTo(99, total))
    }

    @Test
    fun liveFollowsNewMoves() {
        assertTrue(HistoryView.LIVE.isLive(total))
        assertTrue(HistoryView.LIVE.isLive(total + 1))
        assertFalse(HistoryView(2).isLive(total))
    }

    @Test
    fun shownPositionMatchesPly() {
        var game = Game.new()
        listOf("e4", "e5", "Nf3").forEach { game = game.playSan(it)!! }
        val start = game.shownAt(HistoryView(0))
        assertEquals(Position.START, start.position)
        assertNull(start.lastMove)
        val afterE5 = game.shownAt(HistoryView(2))
        assertEquals("e7e5", afterE5.lastMove?.toUci())
        assertFalse(afterE5.isLive)
        assertTrue(game.shownAt(HistoryView.LIVE).isLive)
        assertEquals(1, game.truncatedTo(1).ply)
    }
}
