package com.chesstrainer.app.feature.game

import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GameOverInfoTest {

    private val foolsMate = listOf("f3", "e5", "g4", "Qh4#").fold(Game.new()) { g, s -> g.playSan(s)!! }

    @Test
    fun describesResultFromTheUsersSide() {
        val asWhite = gameOverInfo(foolsMate, Color.WHITE, emptyList())!!
        assertEquals("You lost", asWhite.title)
        assertEquals("by checkmate", asWhite.reason)
        assertEquals(GameOverTone.LOSS, asWhite.tone)
        assertEquals(GameOverTone.WIN, gameOverInfo(foolsMate, Color.BLACK, emptyList())!!.tone)
        assertEquals("by resignation", gameOverInfo(Game.new().resign(Color.BLACK), Color.WHITE, emptyList())!!.reason)
    }

    @Test
    fun noCardWhileTheGameIsOn() {
        assertNull(gameOverInfo(Game.new(), Color.WHITE, emptyList()))
    }
}
