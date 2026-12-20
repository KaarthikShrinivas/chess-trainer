package com.chesstrainer.app.ai

import java.io.File

/**
 * Where downloaded models live: one folder outside backups (a model is up to 1 GB and can be downloaded again).
 * A model counts as installed only once its download finished and was renamed from the ".part" file.
 *
 * @param freeSpace bytes the app may still write in a folder; the app passes Android's StorageManager figure,
 *   which counts cache the system can clear.
 */
class CoachModelFiles(private val directory: File, private val freeSpace: (File) -> Long) {

    fun installed(spec: CoachModelSpec): File = File(directory, spec.fileName)

    fun partial(spec: CoachModelSpec): File = File(directory, spec.fileName + PART_SUFFIX)

    fun isInstalled(spec: CoachModelSpec): Boolean = installed(spec).isFile

    /** Bytes already downloaded towards [spec]. */
    fun downloadedBytes(spec: CoachModelSpec): Long = partial(spec).takeIf { it.isFile }?.length() ?: 0L

    /** Free space where models are stored. */
    fun freeBytes(): Long {
        directory.mkdirs()
        return freeSpace(directory)
    }

    /** True when the rest of the download fits, with [SPACE_MARGIN] left over for the rest of the app. */
    fun hasRoomFor(spec: CoachModelSpec): Boolean = freeBytes() - (spec.bytes - downloadedBytes(spec)) >= SPACE_MARGIN

    /** Removes the model and any half-finished download. */
    fun delete(spec: CoachModelSpec) {
        installed(spec).delete()
        partial(spec).delete()
    }

    fun ensureDirectory(): File = directory.apply { mkdirs() }

    companion object {
        const val PART_SUFFIX = ".part"

        /** Space kept free after a download so games and reviews can still be saved. */
        const val SPACE_MARGIN = 300L * 1024 * 1024
    }
}
