package com.chesstrainer.engine

import com.chesstrainer.core.position.Position
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.Closeable

/** What the rest of the app needs from an engine. Implementations must be safe to call concurrently. */
interface ChessEngine : Closeable {

    /** Clears engine state between unrelated games. */
    suspend fun newGame()

    /** Searches a position. A position with no legal moves returns an empty result without asking the engine. */
    suspend fun search(position: Position, limit: SearchLimit): SearchResult
}

/** Engine settings applied once at start-up. */
data class EngineConfig(
    val threads: Int = 1,
    val hashMb: Int = 32,
    val extraOptions: Map<String, String> = emptyMap(),
) {
    init {
        require(threads >= 1) { "threads must be >= 1" }
        require(hashMb >= 1) { "hashMb must be >= 1" }
    }
}

/**
 * [ChessEngine] backed by a UCI process. The process is started lazily on first use,
 * and options are re-sent only when they change.
 */
class UciChessEngine(
    private val processFactory: () -> EngineProcess,
    private val config: EngineConfig = EngineConfig(),
    private val clientFactory: (EngineProcess) -> UciClient = { UciClient(it) },
) : ChessEngine {

    private val startMutex = Mutex()

    /** Keeps "set MultiPV" and the search that needs it together when callers overlap (bot + review). */
    private val searchMutex = Mutex()
    private var client: UciClient? = null
    private var currentMultiPv = 1

    /** Name reported by the engine, available after the first call. */
    var info: EngineInfo? = null
        private set

    override suspend fun newGame() {
        ensureStarted().newGame()
    }

    override suspend fun search(position: Position, limit: SearchLimit): SearchResult {
        if (position.legalMoves().isEmpty()) return SearchResult(bestMove = null, lines = emptyList())
        val uci = ensureStarted()
        return searchMutex.withLock {
            if (limit.multiPv != currentMultiPv) {
                uci.setOption("MultiPV", limit.multiPv.toString())
                currentMultiPv = limit.multiPv
            }
            uci.search(position.toFen(), limit, searchTimeout(limit))
        }
    }

    override fun close() {
        client?.close()
        client = null
    }

    private suspend fun ensureStarted(): UciClient = startMutex.withLock {
        client ?: start().also { client = it }
    }

    private suspend fun start(): UciClient {
        val uci = clientFactory(processFactory())
        try {
            info = uci.handshake()
            uci.setOption("Threads", config.threads.toString())
            uci.setOption("Hash", config.hashMb.toString())
            config.extraOptions.forEach { (name, value) -> uci.setOption(name, value) }
            currentMultiPv = 1
        } catch (e: EngineException) {
            uci.close()
            throw e
        }
        return uci
    }

    private fun searchTimeout(limit: SearchLimit): Long =
        (limit.moveTimeMs ?: 0L) + SEARCH_TIMEOUT_MARGIN_MS

    private companion object {
        const val SEARCH_TIMEOUT_MARGIN_MS = 30_000L
    }
}
