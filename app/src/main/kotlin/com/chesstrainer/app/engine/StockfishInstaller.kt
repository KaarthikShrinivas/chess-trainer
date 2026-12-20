package com.chesstrainer.app.engine

import android.content.Context
import java.io.File

/**
 * Locates the Stockfish executable and copies its network file out of the APK on first use.
 * The network must be a real file because Stockfish opens it by path.
 */
class StockfishInstaller(
    private val context: Context,
    private val netAssetName: String,
    /** Size of the network; the asset is compressed in the APK, so its size can't be read from it. */
    private val netBytes: Long,
) {

    /** The executable Android extracted from jniLibs at install time. */
    val executable: File
        get() = File(context.applicationInfo.nativeLibraryDir, EXECUTABLE_NAME)

    /**
     * Where the network lives once installed: in no-backup storage, because it is rebuilt from the APK
     * and its ~100 MB would push the app over Android's backup quota (so nothing would be backed up).
     */
    val networkFile: File
        get() = File(File(context.noBackupFilesDir, ENGINE_DIR), netAssetName)

    /** Copies the network if it is missing or incomplete. Blocking: call off the main thread. */
    @Synchronized
    fun ensureNetwork(): File {
        val target = networkFile
        if (target.isFile && target.length() == netBytes) return target

        target.parentFile?.mkdirs()
        val temp = File(target.parentFile, "$netAssetName.part")
        context.assets.open(netAssetName).use { input -> temp.outputStream().use { input.copyTo(it) } }
        check(temp.length() == netBytes) { "Network copy is incomplete" }
        check(temp.renameTo(target)) { "Could not install network to $target" }
        deleteOtherNetworks(target)
        File(context.filesDir, ENGINE_DIR).deleteRecursively() // where earlier versions kept it
        return target
    }

    /** An app update can switch networks; the old ~100 MB file would otherwise stay forever. */
    private fun deleteOtherNetworks(keep: File) {
        keep.parentFile?.listFiles()?.filter { it != keep }?.forEach { it.delete() }
    }

    private companion object {
        const val EXECUTABLE_NAME = "libstockfish.so"
        const val ENGINE_DIR = "stockfish"
    }
}
