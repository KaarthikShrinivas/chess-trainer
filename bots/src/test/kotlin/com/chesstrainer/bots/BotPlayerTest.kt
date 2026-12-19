package com.chesstrainer.bots

import com.chesstrainer.core.model.Move
import com.chesstrainer.core.position.Position
import com.chesstrainer.engine.ChessEngine
import com.chesstrainer.engine.EngineLine
import com.chesstrainer.engine.EngineScore
import com.chesstrainer.engine.SearchLimit
import com.chesstrainer.engine.SearchResult
import kotlinx.coroutines.runBlocking
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BotPlayerTest {

    private class RecordingEngine : ChessEngine {
        val limits = mutableListOf<SearchLimit>()
        override suspend fun newGame() = Unit
        override suspend fun search(position: Position, limit: SearchLimit): SearchResult {
            limits.add(limit)
            val move = Move.parseUci("e2e4")!!
            return SearchResult(move, listOf(EngineLine(1, 1, EngineScore.Centipawns(30), listOf(move))))
        }
        override fun close() = Unit
    }

    @Test
    fun searchesWithTheBotsStrength(): Unit = runBlocking {
        val engine = RecordingEngine()
        val bot = BotCatalog.byId("titan")!!
        val move = BotPlayer(engine, BotMoveSelector(Random(0))).chooseMove(Position.START, bot)
        assertEquals("e2e4", move?.toUci())
        assertEquals(
            SearchLimit(
                depth = bot.strength.depth,
                moveTimeMs = BotPlayer.UNTIMED_MAX_THINK_MS,
                multiPv = bot.strength.candidates,
            ),
            engine.limits.single(),
        )
    }

    @Test
    fun returnsNullWhenGameIsOver(): Unit = runBlocking {
        val mated = Position.fromFen("rnb1kbnr/pppp1ppp/8/4p3/6Pq/5P2/PPPPP2P/RNBQKBNR w KQkq - 1 3")
        assertNull(BotPlayer(RecordingEngine()).chooseMove(mated, BotCatalog.all.first()))
    }
}
