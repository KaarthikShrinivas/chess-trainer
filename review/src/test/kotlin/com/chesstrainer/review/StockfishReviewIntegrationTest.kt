package com.chesstrainer.review

import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Color
import com.chesstrainer.engine.EngineConfig
import com.chesstrainer.engine.NativeEngineProcess
import com.chesstrainer.engine.UciChessEngine
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Reviews a short trap game with real Stockfish. Runs only when STOCKFISH_PATH (desktop build)
 * and STOCKFISH_NET (.nnue file) are set, like the engine integration test.
 */
class StockfishReviewIntegrationTest {

    @Test
    fun reviewsTrapGameSensibly(): Unit = runBlocking {
        val path = System.getenv("STOCKFISH_PATH") ?: return@runBlocking
        val net = System.getenv("STOCKFISH_NET") ?: return@runBlocking
        val engine = UciChessEngine(
            { NativeEngineProcess(File(path)) },
            EngineConfig(extraOptions = mapOf("EvalFile" to net)),
        )
        // Blackburne Shilling trap: 5.Nxe5? Qg5! 6.Nxf7?? Qxg2 ... Nf3#.
        val sans = "e4 e5 Nf3 Nc6 Bc4 Nd4 Nxe5 Qg5 Nxf7 Qxg2 Rf1 Qxe4+ Be2 Nf3#".split(" ")
        val game = sans.fold(Game.new()) { g, s -> g.playSan(s)!! }
        val evals = engine.use {
            GameAnalyzer(it, AnalysisSettings(depth = 12, maxMillisPerPosition = 500)).evaluate(
                game,
            )
        }
        val review = ReviewBuilder.build(game, evals, OpeningBook.loadBundled())

        review.moves.forEach {
            println(
                "${it.ply}. ${it.san} ${it.moveClass} acc=${"%.0f".format(it.accuracy)} best=${it.bestSan}",
            )
        }
        println(
            "accuracy white=${review.accuracy(Color.WHITE)} black=${review.accuracy(Color.BLACK)} opening=${review.opening}",
        )

        assertEquals(MoveClass.BOOK, review.moves[0].moveClass)
        assertTrue(
            review.moves[8].moveClass in setOf(MoveClass.MISTAKE, MoveClass.BLUNDER),
            "Nxf7 was ${review.moves[8].moveClass}",
        )
        assertTrue(review.moves.last().moveClass in setOf(MoveClass.BEST, MoveClass.GREAT, MoveClass.BRILLIANT))
        assertTrue(review.accuracy(Color.BLACK)!! > review.accuracy(Color.WHITE)!!)
    }
}
