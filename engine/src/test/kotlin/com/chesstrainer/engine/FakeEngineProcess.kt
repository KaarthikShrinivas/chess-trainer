package com.chesstrainer.engine

import java.io.IOException
import java.util.concurrent.LinkedBlockingQueue

/** Scripted engine: replies to each command with lines chosen by [responder]. */
class FakeEngineProcess(private val responder: (String) -> List<String>) : EngineProcess {

    val sent = mutableListOf<String>()
    private val output = LinkedBlockingQueue<String>()

    @Volatile private var closed = false

    @Synchronized
    override fun send(command: String) {
        if (closed) throw IOException("closed") // like a pipe to an exited process
        sent.add(command)
        responder(command).forEach(output::put)
    }

    override fun readLine(): String? {
        val line = output.take()
        return if (line == EOF) null else line
    }

    override fun close() {
        closed = true
        output.put(EOF)
    }

    companion object {
        private const val EOF = "\u0000EOF"

        /** Minimal Stockfish-like replies; [searchLines] answer every "go". */
        fun stockfishLike(searchLines: List<String>): FakeEngineProcess = FakeEngineProcess { command ->
            when {
                command == "uci" -> listOf("id name FakeFish 1", "id author Tests", "uciok")
                command == "isready" -> listOf("readyok")
                command.startsWith("go") -> searchLines
                else -> emptyList()
            }
        }
    }
}
