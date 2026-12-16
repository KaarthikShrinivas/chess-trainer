package com.chesstrainer.engine

import com.chesstrainer.core.position.Position
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Runs only when STOCKFISH_PATH (a desktop build) and STOCKFISH_NET (the .nnue file) are set.
 * Proves the client works against the real engine, not just the fake.
 */
class StockfishIntegrationTest {

    private val binary = System.getProperty("stockfish.path")?.let(::File)
    private val net = System.getProperty("stockfish.net")?.let(::File)

    @Test
    fun findsMateInOneAndReportsMultiPv(): Unit = runBlocking {
        if (binary == null || net == null) return@runBlocking
        val engine = UciChessEngine(
            processFactory = { NativeEngineProcess(binary) },
            config = EngineConfig(extraOptions = mapOf("EvalFile" to net.absolutePath)),
        )
        engine.use {
            val mateInOne = Position.fromFen("6k1/5ppp/8/8/8/8/8/R5K1 w - - 0 1")
            val result = it.search(mateInOne, SearchLimit(depth = 8, multiPv = 3))
            assertEquals("a1a8", result.bestMove?.toUci())
            assertEquals(EngineScore.Mate(1), result.lines.first().score)
            assertEquals(3, result.lines.size)
            assertNotNull(it.info)
            assertTrue(it.info!!.name.startsWith("Stockfish"))
        }
    }
}
