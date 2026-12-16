package com.chesstrainer.engine

import com.chesstrainer.core.position.Position
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

class UciClientCancellationTest {

    /** "go depth 50" searches until stopped; any other "go" answers at once. */
    private fun process() = FakeEngineProcess { command ->
        when {
            command == "isready" -> listOf("readyok")
            command == "go depth 50" -> emptyList()
            command == "stop" -> listOf("info depth 30 score cp 5 pv a2a3", "bestmove a2a3")
            command.startsWith("go") -> listOf("info depth 1 score cp 20 pv e2e4", "bestmove e2e4")
            else -> emptyList()
        }
    }

    @Test
    fun cancelledSearchDoesNotLeakIntoNextSearch(): Unit = runBlocking {
        val fake = process()
        val client = UciClient(fake)
        val fen = Position.START.toFen()

        val longSearch = launch { client.search(fen, SearchLimit(depth = 50), searchTimeoutMs = 60_000) }
        delay(100)
        longSearch.cancel()
        longSearch.join()

        val next = client.search(fen, SearchLimit(depth = 1), searchTimeoutMs = 5_000)
        assertEquals("e2e4", next.bestMove?.toUci())
        assertEquals(1, fake.sent.count { it == "stop" })
        client.close()
    }
}
