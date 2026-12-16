package com.chesstrainer.app.engine

import com.chesstrainer.engine.ChessEngine
import com.chesstrainer.engine.EngineConfig
import com.chesstrainer.engine.NativeEngineProcess
import com.chesstrainer.engine.UciChessEngine

/** Builds the app's Stockfish-backed [ChessEngine]. The engine starts lazily on first search. */
object EngineFactory {

    private const val MAX_THREADS = 4
    private const val HASH_MB = 64

    fun create(installer: StockfishInstaller): ChessEngine {
        val threads = (Runtime.getRuntime().availableProcessors() - 1).coerceIn(1, MAX_THREADS)
        return UciChessEngine(
            processFactory = {
                // Runs inside the first engine call, which callers make off the main thread.
                installer.ensureNetwork()
                NativeEngineProcess(installer.executable)
            },
            config = EngineConfig(
                threads = threads,
                hashMb = HASH_MB,
                extraOptions = mapOf("EvalFile" to installer.networkFile.absolutePath),
            ),
        )
    }
}
