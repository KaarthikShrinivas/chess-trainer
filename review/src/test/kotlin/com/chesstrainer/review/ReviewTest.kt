package com.chesstrainer.review

import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.position.Position
import com.chesstrainer.engine.ChessEngine
import com.chesstrainer.engine.EngineLine
import com.chesstrainer.engine.EngineScore
import com.chesstrainer.engine.SearchLimit
import com.chesstrainer.engine.SearchResult
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ReviewTest {

    private val scholarsMate = listOf("e4", "e5", "Bc4", "Nc6", "Qh5", "Nf6", "Qxf7#").fold(Game.new()) { g, s -> g.playSan(s)!! }

    /** Scores every position as equal, except Black's Nf6 allows mate. */
    private val evals: List<PositionEval> = List(scholarsMate.ply + 1) { ply ->
        when (ply) {
            6 -> PositionEval(EngineScore.Mate(1), Move.parseUci("h5f7")) // White to move, mate in 1
            7 -> PositionEval.CHECKMATED
            else -> PositionEval(EngineScore.Centipawns(20), scholarsMate.moves.getOrNull(ply))
        }
    }

    @Test
    fun buildsReviewWithBlunderBestMoveAndOpening() {
        val review = ReviewBuilder.build(scholarsMate, evals, OpeningBook.loadBundled())
        assertEquals(7, review.moves.size)
        assertEquals(MoveClass.BOOK, review.moves[0].moveClass) // 1.e4
        assertEquals(MoveClass.BLUNDER, review.moves[5].moveClass) // 3...Nf6??
        assertEquals("Qxf7#", review.moves[6].san)
        assertEquals(MoveClass.BEST, review.moves[6].moveClass)
        assertNotNull(review.opening)
        assertTrue(review.accuracy(Color.WHITE)!! > review.accuracy(Color.BLACK)!!)
        assertEquals(1.0, review.whiteWinChance(7), 1e-9) // Black is mated
    }

    @Test
    fun codecRoundTrips() {
        val text = ReviewCodec.encode(evals)
        assertEquals(evals, ReviewCodec.decode(text, evals.size))
        assertEquals(null, ReviewCodec.decode(text, evals.size + 1))
        assertEquals(null, ReviewCodec.decode("garbage", 1))
    }

    @Test
    fun analyzerAsksEngineForEachLivePositionOnly(): Unit = runBlocking {
        val asked = mutableListOf<Position>()
        val engine = object : ChessEngine {
            override suspend fun newGame() = Unit
            override suspend fun search(position: Position, limit: SearchLimit): SearchResult {
                asked += position
                assertEquals(2, limit.multiPv)
                val moves = position.legalMoves()
                return SearchResult(moves[0], moves.take(2).mapIndexed { i, m -> EngineLine(i + 1, 10, EngineScore.Centipawns(30 - i * 50), listOf(m)) })
            }
            override fun close() = Unit
        }
        var lastProgress = 0 to 0
        val result = GameAnalyzer(engine).evaluate(scholarsMate) { done, total -> lastProgress = done to total }
        assertEquals(8, result.size)
        assertEquals(7, asked.size) // final mate position needs no engine
        assertEquals(PositionEval.CHECKMATED, result.last())
        assertEquals(8 to 8, lastProgress)
        assertEquals(EngineScore.Centipawns(-20), result[0].secondScore)
    }
}
