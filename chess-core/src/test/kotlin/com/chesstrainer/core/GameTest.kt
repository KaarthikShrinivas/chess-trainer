package com.chesstrainer.core

import com.chesstrainer.core.game.Game
import com.chesstrainer.core.game.GameResult
import com.chesstrainer.core.game.GameStatus
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Square
import com.chesstrainer.core.position.Position
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class GameTest {

    private fun play(vararg sans: String, start: Game = Game.new()): Game =
        sans.fold(start) { game, san -> requireNotNull(game.playSan(san)) { "Illegal $san" } }

    @Test
    fun detectsCheckmate() {
        val game = play("f3", "e5", "g4", "Qh4#")
        assertEquals(GameStatus.CHECKMATE, game.status)
        assertEquals(GameResult.BLACK_WINS, game.result)
        assertNull(game.playSan("a3"), "no moves after mate")
    }

    @Test
    fun detectsStalemate() {
        val game = Game.new(Position.fromFen("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1"))
        assertEquals(GameStatus.STALEMATE, game.status)
        assertEquals(GameResult.DRAW, game.result)
    }

    @Test
    fun detectsThreefoldRepetition() {
        val game = play("Nf3", "Nf6", "Ng1", "Ng8", "Nf3", "Nf6", "Ng1", "Ng8")
        assertEquals(GameStatus.THREEFOLD_REPETITION, game.status)
    }

    @Test
    fun detectsInsufficientMaterial() {
        listOf(
            "8/8/8/4k3/8/8/8/4K3 w - - 0 1",
            "8/8/8/4k3/8/8/8/4KN2 w - - 0 1",
            "8/8/8/2b1k3/8/8/8/2B1K3 w - - 0 1", // both bishops on dark squares
        ).forEach { fen -> assertTrue(Game.hasInsufficientMaterial(Position.fromFen(fen)), fen) }
    }

    @Test
    fun detectsFiftyMoveRule() {
        val game = Game.new(Position.fromFen("8/8/8/4k3/8/8/8/R3K3 w - - 99 80")).playSan("Ra2")!!
        assertEquals(GameStatus.FIFTY_MOVE_RULE, game.status)
    }

    @Test
    fun undoAndResign() {
        val game = play("e4", "e5")
        assertEquals(1, game.undo().ply)
        val resigned = game.resign(Color.WHITE)
        assertEquals(GameStatus.RESIGNATION, resigned.status)
        assertEquals(GameResult.BLACK_WINS, resigned.result)
    }

    @Test
    fun enPassantCaptureRemovesPawn() {
        val game = play("e4", "a6", "e5", "d5", "exd6")
        assertEquals(null, game.position.pieceAt(Square.parse("d5")!!))
    }

    @Test
    fun atPlyCutsTheGameInOneStep() {
        var game = Game.new()
        listOf("e4", "e5", "Nf3").forEach { game = game.playSan(it)!! }
        val cut = game.atPly(1)
        assertEquals(listOf("e4"), cut.sanMoves)
        assertEquals(game.positionAt(1), cut.position)
        assertEquals(0, game.atPly(-5).ply)
        assertSame(game, game.atPly(99))
    }

    @Test
    fun timeoutIsADrawOnlyWhenTheOpponentCannotMate() {
        fun flag(fen: String) = Game.new(Position.fromFen(fen)).timeout(Color.WHITE).result
        assertEquals(GameResult.DRAW, flag("4k3/8/8/8/8/8/8/R3K3 w - - 0 1"))
        assertEquals(GameResult.DRAW, flag("4k3/8/4n3/8/8/8/8/R3K3 w - - 0 1"))
        assertEquals(GameResult.BLACK_WINS, flag("4k3/8/4n3/8/8/8/4p3/R3K3 w - - 0 1"))
        assertEquals(GameResult.BLACK_WINS, flag("4k3/8/2nn4/8/8/8/8/R3K3 w - - 0 1"))
    }
}
