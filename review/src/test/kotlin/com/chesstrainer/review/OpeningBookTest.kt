package com.chesstrainer.review

import com.chesstrainer.core.game.Game
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OpeningBookTest {

    private val book = OpeningBook.loadBundled()

    private fun after(vararg san: String) = san.fold(Game.new()) { g, m -> g.playSan(m)!! }.position

    @Test
    fun knowsCommonOpenings() {
        assertTrue(book.size > 3000)
        assertEquals("Ruy Lopez", book.lookup(after("e4", "e5", "Nf3", "Nc6", "Bb5"))?.name)
        assertTrue(book.lookup(after("e4", "c5"))!!.name.startsWith("Sicilian Defense"))
        assertNull(book.lookup(after("h4", "h5", "a4", "a5", "Rh3", "Rh6")))
    }

    @Test
    fun parsingSkipsBadLines() {
        val small = OpeningBook.parse(
            sequenceOf("eco\tname\tpgn", "B00\tKing's Pawn\t1. e4", "X\tbroken\t1. e5", "short"),
        )
        assertEquals(1, small.size)
    }
}
