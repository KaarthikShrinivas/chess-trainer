package com.chesstrainer.core

import com.chesstrainer.core.position.FenException
import com.chesstrainer.core.position.Position
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Imported FENs are sanitised before any engine sees them. */
class FenSafetyTest {

    @Test
    fun rejectsTheSideNotToMoveInCheck() {
        assertFailsWith<FenException> { Position.fromFen("4k3/4R3/8/8/8/8/8/4K3 w - - 0 1") }
    }

    @Test
    fun dropsCastlingRightsWithoutKingOrRookAtHome() {
        val position = Position.fromFen("4k3/8/8/8/8/8/8/4K2R w KQkq - 0 1")
        assertEquals("4k3/8/8/8/8/8/8/4K2R w K - 0 1", position.toFen())
    }

    @Test
    fun dropsAnEnPassantSquareThatCannotBeUsed() {
        assertEquals("4k3/8/8/8/8/8/8/4K3 w - - 0 1", Position.fromFen("4k3/8/8/8/8/8/8/4K3 w - e6 0 1").toFen())
        val real = "4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 2"
        assertEquals(real, Position.fromFen(real).toFen())
    }
}
