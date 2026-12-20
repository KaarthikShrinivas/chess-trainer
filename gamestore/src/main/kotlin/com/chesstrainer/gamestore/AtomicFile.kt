package com.chesstrainer.gamestore

import java.io.File
import java.io.IOException

/** Safe file writes for the store. */
internal object AtomicFile {
    /** Suffix of the temporary file used while writing; leftovers are deleted by the store. */
    const val TEMP_SUFFIX = ".tmp"

    /** Writes to a temp file and renames it, so a crash never leaves a half-written file. */
    fun write(target: File, text: String) {
        val temp = File(target.parentFile, target.name + TEMP_SUFFIX)
        temp.writeText(text)
        if (!temp.renameTo(target)) {
            target.delete()
            if (!temp.renameTo(target)) throw IOException("Cannot write $target")
        }
    }
}
