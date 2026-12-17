package com.chesstrainer.review

import com.chesstrainer.core.model.Move
import com.chesstrainer.core.position.Fen
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SacrificeTest {

    private fun sac(fen: String, uci: String) = Sacrifice.isSacrifice(Fen.parse(fen), Move.parseUci(uci)!!)

    @Test
    fun pieceToSquareAttackedByPawnIsSacrifice() {
        // Bishop to b6, where the c7 pawn takes it for free.
        assertTrue(sac("4k3/2p5/8/8/8/8/5B2/4K3 w - - 0 1", "f2b6"))
        // Same bishop to a square nothing attacks.
        assertFalse(sac("4k3/2p5/8/8/8/8/5B2/4K3 w - - 0 1", "f2g3"))
    }

    @Test
    fun queenTakingDefendedPawnIsSacrificeButEvenTradeIsNot() {
        assertTrue(sac("4k3/8/2p5/3p4/8/8/8/3QK3 w - - 0 1", "d1d5")) // Qxd5, cxd5
        assertFalse(sac("4k3/8/2p5/3n4/8/8/8/3NK3 w - - 0 1", "d1f2")) // knight to a safe square
        assertFalse(sac("4k3/8/8/3p4/8/8/8/3QK3 w - - 0 1", "d1d5")) // free pawn, not attacked
    }

    @Test
    fun pawnMovesAreNeverSacrifices() {
        assertFalse(sac("4k3/8/8/3p4/8/8/4P3/4K3 w - - 0 1", "e2e4"))
    }
}
