package com.chesstrainer.app.engine

import android.app.ActivityManager
import android.content.Context
import com.chesstrainer.engine.ChessEngine
import com.chesstrainer.engine.EngineConfig
import com.chesstrainer.engine.NativeEngineProcess
import com.chesstrainer.engine.UciChessEngine

/** Builds the app's Stockfish-backed [ChessEngine]. The engine starts lazily on first search. */
object EngineFactory {

    private const val MAX_THREADS = 4

    fun create(context: Context, installer: StockfishInstaller): ChessEngine {
        val threads = (Runtime.getRuntime().availableProcessors() - 1).coerceIn(1, MAX_THREADS)
        return UciChessEngine(
            processFactory = {
                // Runs inside the first engine call, which callers make off the main thread.
                installer.ensureNetwork()
                NativeEngineProcess(installer.executable)
            },
            config = EngineConfig(
                threads = threads,
                hashMb = EngineMemory.hashMbFor(context),
                extraOptions = mapOf("EvalFile" to installer.networkFile.absolutePath),
            ),
        )
    }
}

/** Picks Stockfish's hash table size from how much memory the phone has. */
internal object EngineMemory {
    private const val LOW_RAM_HASH_MB = 16
    private const val NORMAL_HASH_MB = 32
    private const val LARGE_HASH_MB = 64
    private const val LARGE_RAM_BYTES = 6L * 1024 * 1024 * 1024

    fun hashMbFor(context: Context): Int {
        val manager = context.getSystemService(ActivityManager::class.java) ?: return NORMAL_HASH_MB
        val memory = ActivityManager.MemoryInfo().also(manager::getMemoryInfo)
        return hashMbFor(isLowRam = manager.isLowRamDevice, totalBytes = memory.totalMem)
    }

    fun hashMbFor(isLowRam: Boolean, totalBytes: Long): Int = when {
        isLowRam -> LOW_RAM_HASH_MB
        totalBytes >= LARGE_RAM_BYTES -> LARGE_HASH_MB
        else -> NORMAL_HASH_MB
    }
}
