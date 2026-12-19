package com.chesstrainer.engine

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ClosedReceiveChannelException
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.Closeable
import java.io.IOException

/** Thrown when the engine stops responding or exits. */
class EngineException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)

/**
 * Low-level UCI protocol client. Calls are serialised, so it is safe to use from several coroutines.
 * A background reader moves engine output into a channel, which lets every wait have a timeout.
 */
class UciClient(
    private val process: EngineProcess,
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val replyTimeoutMs: Long = DEFAULT_REPLY_TIMEOUT_MS,
) : Closeable {

    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val output = Channel<String>(Channel.UNLIMITED)
    private val mutex = Mutex()

    init {
        scope.launch {
            while (true) {
                val line = process.readLine() ?: break
                output.send(line)
            }
            output.close()
        }
    }

    /** Runs the "uci" handshake. */
    suspend fun handshake(): EngineInfo = mutex.withLock {
        send("uci")
        var name = "Unknown engine"
        var author = ""
        readUntil("uciok") { line ->
            when {
                line.startsWith("id name ") -> name = line.removePrefix("id name ").trim()
                line.startsWith("id author ") -> author = line.removePrefix("id author ").trim()
            }
        }
        EngineInfo(name, author)
    }

    suspend fun setOption(name: String, value: String) = mutex.withLock {
        send("setoption name $name value $value")
        awaitReadyLocked()
    }

    suspend fun newGame() = mutex.withLock {
        send("ucinewgame")
        awaitReadyLocked()
    }

    /**
     * Searches [fen] within [limit] and returns the best move with the deepest line per rank.
     * [searchTimeoutMs] bounds the whole search; on timeout the engine is told to stop.
     */
    suspend fun search(fen: String, limit: SearchLimit, searchTimeoutMs: Long): SearchResult = mutex.withLock {
        send("position fen $fen")
        send(goCommand(limit))
        val lines = sortedMapOf<Int, EngineLine>()
        val bestLine = try {
            readUntilMatch(searchTimeoutMs, UciParser::isBestMove) { line -> collectLine(line, lines) }
        } catch (expectedTimeout: EngineException) {
            // Out of time: stop the search and use the best move the engine has found so far.
            stopAndDrainLocked()
        } catch (e: CancellationException) {
            // The caller gave up. Stop the search and consume its "bestmove" so the next
            // command does not read this search's output.
            withContext(NonCancellable) { runCatching { stopAndDrainLocked() } }
            throw e
        }
        SearchResult(UciParser.parseBestMove(bestLine), lines.values.toList())
    }

    override fun close() {
        runCatching { process.close() }
        scope.cancel()
    }

    // ---- Internals -----------------------------------------------------------------------------

    private fun collectLine(line: String, into: MutableMap<Int, EngineLine>) {
        val info = UciParser.parseInfo(line) ?: return
        val previous = into[info.rank]
        if (previous == null || info.depth >= previous.depth) into[info.rank] = info
    }

    private suspend fun stopAndDrainLocked(): String {
        send("stop")
        return readUntilMatch(replyTimeoutMs, UciParser::isBestMove) {}
    }

    private suspend fun awaitReadyLocked() {
        send("isready")
        readUntil("readyok") {}
    }

    private fun send(command: String) {
        try {
            process.send(command)
        } catch (e: IOException) {
            throw EngineException("Engine is not running", e)
        }
    }

    private suspend fun readUntil(terminator: String, onLine: (String) -> Unit) {
        readUntilMatch(replyTimeoutMs, { it == terminator }, onLine)
    }

    /** Reads lines until [isLast] matches, returning that line. */
    private suspend fun readUntilMatch(
        timeoutMs: Long,
        isLast: (String) -> Boolean,
        onLine: (String) -> Unit,
    ): String = try {
        withTimeout(timeoutMs) {
            var line = output.receive()
            while (!isLast(line)) {
                onLine(line)
                line = output.receive()
            }
            line
        }
    } catch (e: ClosedReceiveChannelException) {
        throw EngineException("Engine exited", e)
    } catch (e: TimeoutCancellationException) {
        throw EngineException("Engine did not answer within $timeoutMs ms", e)
    }

    private fun goCommand(limit: SearchLimit): String = buildString {
        append("go")
        limit.depth?.let { append(" depth ").append(it) }
        limit.moveTimeMs?.let { append(" movetime ").append(it) }
        limit.nodes?.let { append(" nodes ").append(it) }
    }

    companion object {
        const val DEFAULT_REPLY_TIMEOUT_MS = 10_000L
    }
}
