package com.chesstrainer.app.engine

import android.content.Context
import java.io.File

/**
 * Locates the Stockfish executable and copies its network file out of the APK on first use.
 * The network must be a real file because Stockfish opens it by path.
 */
class StockfishInstaller(private val context: Context, private val netAssetName: String) {

    /** The executable Android extracted from jniLibs at install time. */
    val executable: File
        get() = File(context.applicationInfo.nativeLibraryDir, EXECUTABLE_NAME)

    /** Where the network lives once installed. */
    val networkFile: File
        get() = File(File(context.filesDir, ENGINE_DIR), netAssetName)

    /** Copies the network if it is missing or incomplete. Blocking: call off the main thread. */
    @Synchronized
    fun ensureNetwork(): File {
        val target = networkFile
        val expectedSize = assetSize()
        if (target.isFile && target.length() == expectedSize) return target

        target.parentFile?.mkdirs()
        val temp = File(target.parentFile, "$netAssetName.part")
        context.assets.open(netAssetName).use { input -> temp.outputStream().use { input.copyTo(it) } }
        check(temp.length() == expectedSize) { "Network copy is incomplete" }
        check(temp.renameTo(target)) { "Could not install network to $target" }
        return target
    }

    private fun assetSize(): Long = context.assets.openFd(netAssetName).use { it.length }

    private companion object {
        const val EXECUTABLE_NAME = "libstockfish.so"
        const val ENGINE_DIR = "stockfish"
    }
}
