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

    private val scholarsMate = listOf("e4", "e5", "Bc4", "Nc6", "Qh5", "Nf6", "Qxf7#").fold(Game.new()) { g, s ->
        g.playSan(
            s,
        )!!
    }

    /** Scores every position as equal, except Black's Nf6 allows mate. */
    private val evals: List<PositionEval> = List(scholarsMate.ply + 1) { ply ->
        when (ply) {
            5 -> PositionEval(EngineScore.Centipawns(20), Move.parseUci("g7g6")) // Black's best defends f7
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
    fun winChanceFollowsSideToMoveWhenBlackStarts() {
        val start = Position.fromFen("4k3/8/8/8/8/8/4P3/4K3 b - - 0 1")
        val game = Game.new(start).playSan("Kd7")!!
        // Black to move at ply 0 and is losing (20%); White to move at ply 1 and is winning (80%).
        val evals = listOf(
            PositionEval(EngineScore.Centipawns(-377), null),
            PositionEval(EngineScore.Centipawns(377), null),
        )
        val review = ReviewBuilder.build(game, evals, book = null)
        assertEquals(Color.BLACK, review.sideToMove(0))
        assertTrue(review.whiteWinChance(0) > 0.5)
        assertTrue(review.whiteWinChance(1) > 0.5)
        assertEquals(Color.BLACK, review.moves.single().color)
    }

    @Test
    fun engineBestMoveIsNeverAnErrorEvenWhenTheNextSearchDisagrees() {
        val e4 = Move.parseUci("e2e4")!!
        val d4 = Move.parseUci("d2d4")!!
        val before = PositionEval(
            EngineScore.Centipawns(60),
            best = e4,
            secondScore = EngineScore.Centipawns(40),
            secondBest = d4,
        )
        // The next search (opponent to move) thinks White is only slightly better: noise, not a mistake.
        val noisyAfter = PositionEval(EngineScore.Centipawns(-5))
        assertEquals(before.winChance, ReviewBuilder.playedMoveWin(e4, before, noisyAfter), 1e-9)
        // The second-best move is scored from the same search as the best one.
        assertEquals(
            WinChance.of(EngineScore.Centipawns(40)),
            ReviewBuilder.playedMoveWin(d4, before, noisyAfter),
            1e-9,
        )
        // Any other move can't score better than the second-best one.
        val other = Move.parseUci("a2a3")!!
        val optimisticAfter = PositionEval(EngineScore.Centipawns(-90))
        assertEquals(
            WinChance.of(EngineScore.Centipawns(40)),
            ReviewBuilder.playedMoveWin(other, before, optimisticAfter),
            1e-9,
        )
    }

    @Test
    fun readsReviewsSavedInTheOldFormat() {
        val v1 = "chess-trainer-review v1\ncp:30\te2e4\tcp:8\nmate:0\t-\t-\n"
        val evals = ReviewCodec.decode(v1, 2)
        assertEquals(
            PositionEval(EngineScore.Centipawns(30), Move.parseUci("e2e4"), EngineScore.Centipawns(8)),
            evals?.first(),
        )
    }

    @Test
    fun codecRoundTrips() {
        val text = ReviewCodec.encode(evals)
        assertEquals(evals, ReviewCodec.decode(text, evals.size))
        assertEquals(null, ReviewCodec.decode(text, evals.size + 1))
        assertEquals(null, ReviewCodec.decode("garbage", 1))
        assertEquals(evals.take(1), ReviewCodec.decodePartial(ReviewCodec.encode(evals.take(1)), evals.size))
        assertEquals(evals.take(1), ReviewCodec.decodePartial(text, 1))
        assertEquals(emptyList(), ReviewCodec.decodePartial("garbage", 3))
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
                return SearchResult(
                    moves[0],
                    moves.take(2).mapIndexed { i, m ->
                        EngineLine(
                            i + 1,
                            10,
                            EngineScore.Centipawns(30 - i * 50),
                            listOf(m),
                        )
                    },
                )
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

        // Resuming after five positions only searches the rest, and checkpoints each new one.
        asked.clear()
        val checkpoints = mutableListOf<Int>()
        val resumed = GameAnalyzer(engine).evaluate(
            scholarsMate,
            resumeFrom = result.take(5),
            onCheckpoint = { checkpoints += it.size },
        )
        assertEquals(result, resumed)
        assertEquals(2, asked.size)
        assertEquals(listOf(6, 7, 8), checkpoints)
    }
}
