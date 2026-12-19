package com.chesstrainer.engine

import com.chesstrainer.core.model.Move
import com.chesstrainer.core.position.Position
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UciChessEngineTest {

    private val searchOutput = listOf(
        "info depth 1 multipv 1 score cp 10 pv d2d4",
        "info depth 2 multipv 1 score cp 30 pv e2e4 e7e5",
        "info depth 2 multipv 2 score cp 20 pv d2d4 d7d5",
        "bestmove e2e4 ponder e7e5",
    )

    @Test
    fun startsLazilyAndKeepsDeepestLinePerRank(): Unit = runBlocking {
        val process = FakeEngineProcess.stockfishLike(searchOutput)
        val engine = UciChessEngine({ process }, EngineConfig(threads = 2, hashMb = 16))

        val result = engine.search(Position.START, SearchLimit(depth = 2, multiPv = 2))

        assertEquals(Move.parseUci("e2e4"), result.bestMove)
        assertEquals(listOf(1, 2), result.lines.map { it.rank })
        assertEquals(EngineScore.Centipawns(30), result.lines.first().score)
        assertEquals("FakeFish 1", engine.info?.name)
        assertTrue("setoption name Threads value 2" in process.sent)
        assertTrue("setoption name MultiPV value 2" in process.sent)
        assertTrue(process.sent.any { it.startsWith("position fen ") })
        assertTrue("go depth 2" in process.sent)
        engine.close()
    }

    @Test
    fun sendsMultiPvOnlyWhenItChanges(): Unit = runBlocking {
        val process = FakeEngineProcess.stockfishLike(searchOutput)
        val engine = UciChessEngine({ process })
        repeat(3) { engine.search(Position.START, SearchLimit(depth = 2, multiPv = 3)) }
        assertEquals(1, process.sent.count { it == "setoption name MultiPV value 3" })
        engine.close()
    }

    @Test
    fun releasesWhenIdleAndRestartsOnNextSearch(): Unit = runBlocking {
        var starts = 0
        val engine = UciChessEngine({
            starts++
            FakeEngineProcess.stockfishLike(searchOutput)
        })
        assertTrue(!engine.releaseIfIdle(), "nothing to release before the first search")

        engine.search(Position.START, SearchLimit(depth = 2))
        assertTrue(engine.releaseIfIdle())
        engine.search(Position.START, SearchLimit(depth = 2, multiPv = 2))

        assertEquals(2, starts)
        engine.close()
    }

    @Test
    fun restartsAfterTheEngineDies(): Unit = runBlocking {
        val processes = mutableListOf<FakeEngineProcess>()
        val engine = UciChessEngine({ FakeEngineProcess.stockfishLike(searchOutput).also { processes += it } })
        engine.search(Position.START, SearchLimit(depth = 2))
        processes.last().close() // the system killed the engine
        assertFailsWith<EngineException> { engine.search(Position.START, SearchLimit(depth = 2)) }
        assertEquals(Move.parseUci("e2e4"), engine.search(Position.START, SearchLimit(depth = 2)).bestMove)
        assertEquals(2, processes.size)
        engine.close()
    }

    @Test
    fun skipsEngineWhenNoLegalMoves(): Unit = runBlocking {
        var started = false
        val engine = UciChessEngine({
            started = true
            FakeEngineProcess.stockfishLike(searchOutput)
        })
        val mated = Position.fromFen("rnb1kbnr/pppp1ppp/8/4p3/6Pq/5P2/PPPPP2P/RNBQKBNR w KQkq - 1 3")
        val result = engine.search(mated, SearchLimit(depth = 5))
        assertNull(result.bestMove)
        assertTrue(!started)
    }

    @Test
    fun reportsSilentEngineAsError(): Unit = runBlocking {
        val silent = FakeEngineProcess { emptyList() }
        val engine = UciChessEngine({ silent }, clientFactory = { UciClient(it, replyTimeoutMs = 200) })
        assertFailsWith<EngineException> { engine.newGame() }
    }

    @Test
    fun rejectsInvalidLimits() {
        assertFailsWith<IllegalArgumentException> { SearchLimit() }
        assertFailsWith<IllegalArgumentException> { SearchLimit(depth = 0) }
        assertFailsWith<IllegalArgumentException> { SearchLimit(depth = 5, multiPv = 0) }
    }
}
