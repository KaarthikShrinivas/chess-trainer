package com.chesstrainer.core

import com.chesstrainer.core.clock.ChessClock
import com.chesstrainer.core.clock.TimeCategory
import com.chesstrainer.core.clock.TimeControl
import com.chesstrainer.core.clock.TimeControls
import com.chesstrainer.core.game.Game
import com.chesstrainer.core.game.GameResult
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.position.Fen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ClockTest {

    private val blitz = TimeControl(initialSeconds = 180, incrementSeconds = 2)

    @Test
    fun clockDoesNotRunBeforeFirstMove() {
        val clock = ChessClock.start(blitz)
        assertEquals(180_000, clock.remaining(Color.WHITE, now = 99_000))
        assertNull(clock.running)
    }

    @Test
    fun moveChargesMoverAndAddsIncrement() {
        val clock = ChessClock.start(blitz)
            .afterMove(Color.WHITE, now = 0) // starts Black's clock, no charge for White
            .afterMove(Color.BLACK, now = 5_000) // Black used 5 s, gains 2 s
        assertEquals(177_000, clock.remaining(Color.BLACK, now = 10_000))
        assertEquals(180_000 - 1_000, clock.remaining(Color.WHITE, now = 6_000))
        assertEquals(Color.WHITE, clock.running)
    }

    @Test
    fun flagsWhenTimeRunsOutAndStopFreezes() {
        val clock = ChessClock.start(TimeControl(60)).afterMove(Color.WHITE, now = 0)
        assertNull(clock.flagged(now = 59_999))
        assertEquals(Color.BLACK, clock.flagged(now = 60_000))
        val stopped = clock.stop(now = 30_000)
        assertEquals(30_000, stopped.remaining(Color.BLACK, now = 999_999))
        assertNull(stopped.running)
    }

    @Test
    fun timeControlIdsRoundTripAndCategoriesMatchConvention() {
        TimeControls.all.forEach { assertEquals(it, TimeControl.parse(it.id)) }
        assertNull(TimeControl.parse("abc"))
        assertNull(TimeControl.parse("0+1"))
        assertEquals(TimeCategory.BULLET, TimeControl(120, 1).category)
        assertEquals(TimeCategory.BLITZ, TimeControl(180).category)
        assertEquals(TimeCategory.BLITZ, TimeControl(300, 5).category)
        assertEquals(TimeCategory.RAPID, TimeControl(600).category)
        assertEquals("3 | 2", blitz.label)
        assertEquals("10 min", TimeControl(600).label)
    }

    @Test
    fun timeoutAgainstLoneKingIsDraw() {
        val loneBlackKing = Game.new(Fen.parse("4k3/8/8/8/8/8/8/4K2Q w - - 0 1"))
        assertEquals(GameResult.DRAW, loneBlackKing.timeout(Color.WHITE).result)
        assertEquals(GameResult.WHITE_WINS, loneBlackKing.timeout(Color.BLACK).result)
    }
}
