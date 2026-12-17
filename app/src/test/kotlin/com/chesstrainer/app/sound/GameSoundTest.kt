package com.chesstrainer.app.sound

import com.chesstrainer.core.model.Move
import com.chesstrainer.core.position.Fen
import com.chesstrainer.core.position.Position
import kotlin.test.Test
import kotlin.test.assertEquals

class GameSoundTest {

    private fun soundFor(fen: String, uci: String): GameSound {
        val before = Fen.parse(fen)
        val move = Move.parseUci(uci)!!
        return soundForMove(before, move, before.play(move))
    }

    @Test
    fun quietMoveCaptureAndCastle() {
        assertEquals(GameSound.MOVE, soundFor(Position.START.toFen(), "e2e4"))
        assertEquals(GameSound.CAPTURE, soundFor("4k3/8/8/3p4/4P3/8/8/4K3 w - - 0 1", "e4d5"))
        assertEquals(GameSound.CASTLE, soundFor("4k3/8/8/8/8/8/8/4K2R w K - 0 1", "e1g1"))
    }

    @Test
    fun promotionAndCheckPriority() {
        assertEquals(GameSound.PROMOTE, soundFor("8/P6k/8/8/8/8/8/4K3 w - - 0 1", "a7a8q"))
        assertEquals(GameSound.CHECK, soundFor("4k3/8/8/8/8/8/8/R3K3 w - - 0 1", "a1a8"))
        assertEquals(GameSound.CHECK, soundFor("k7/2P5/8/8/8/8/8/4K3 w - - 0 1", "c7c8q"))
    }
}
