package com.chesstrainer.app.feature.games

import android.content.ContentResolver
import android.net.Uri
import java.io.IOException

/** Writes text to a file the user chose, replacing what it held. */
class DocumentTextWriter(private val resolver: ContentResolver) {

    /** Blocking: call off the main thread. @throws IOException with a user-facing message. */
    fun write(uri: Uri, text: String) {
        try {
            val stream = resolver.openOutputStream(uri, TRUNCATE) ?: throw IOException("No stream for $uri")
            stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
        } catch (e: IOException) {
            throw IOException("Couldn't write to that file.", e)
        } catch (e: SecurityException) {
            throw IOException("The app isn't allowed to write to that file.", e)
        }
    }

    private companion object {
        /** Write and truncate, so a shorter export leaves nothing of a longer old file behind. */
        const val TRUNCATE = "wt"
    }
}
