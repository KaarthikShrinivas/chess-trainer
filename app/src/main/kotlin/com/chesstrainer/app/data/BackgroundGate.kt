package com.chesstrainer.app.data

import com.chesstrainer.core.position.Position
import com.chesstrainer.engine.ChessEngine
import com.chesstrainer.engine.SearchLimit
import com.chesstrainer.engine.SearchResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Lets a screen that needs the engine right now (a bot game with a running clock) pause background
 * reviews, which share the same engine. Background work waits before each search while any hold is open.
 */
class BackgroundGate {
    private val holders = MutableStateFlow(0)

    /** True while background engine work is paused. */
    val isHeld: Boolean get() = holders.value > 0

    /** Pauses background work until the returned handle is closed. Closing twice is harmless. */
    fun hold(): AutoCloseable {
        holders.update { it + 1 }
        val closed = AtomicBoolean(false)
        return AutoCloseable { if (closed.compareAndSet(false, true)) holders.update { it - 1 } }
    }

    /** Returns at once when nothing holds the gate; otherwise when the last hold is closed. */
    suspend fun awaitOpen() {
        holders.first { it == 0 }
    }
}

/** [engine] for background work: every call first waits for [gate] to be open. */
class GatedEngine(private val engine: ChessEngine, private val gate: BackgroundGate) : ChessEngine by engine {
    override suspend fun newGame() {
        gate.awaitOpen()
        engine.newGame()
    }

    override suspend fun search(position: Position, limit: SearchLimit): SearchResult {
        gate.awaitOpen()
        return engine.search(position, limit)
    }
}
