package com.chesstrainer.app.feature.importer

import android.content.ContentResolver
import android.net.Uri
import androidx.compose.foundation.layout.size
import com.chesstrainer.importer.ImportException
import com.chesstrainer.importer.readAtMost
import java.io.IOException

/** Reads a user-picked text file (e.g. a PGN), refusing files too large to be game collections. */
class DocumentTextReader(private val resolver: ContentResolver, private val maxBytes: Int = MAX_BYTES) {

    /** Blocking: call off the main thread. @throws ImportException with a user-facing message. */
    fun read(uri: Uri): String {
        val bytes = try {
            resolver.openInputStream(uri)?.use { it.readAtMost(maxBytes) }
        } catch (e: IOException) {
            throw ImportException("Couldn't open that file.", e)
        } catch (e: SecurityException) {
            throw ImportException("The app isn't allowed to open that file.", e)
        } ?: throw ImportException("Couldn't open that file.")
        if (bytes.size > maxBytes) throw ImportException("That file is larger than ${maxBytes / BYTES_PER_MB} MB.")
        return bytes.toString(Charsets.UTF_8)
    }

    private companion object {
        const val BYTES_PER_MB = 1024 * 1024
        const val MAX_BYTES = 10 * BYTES_PER_MB
    }
}
