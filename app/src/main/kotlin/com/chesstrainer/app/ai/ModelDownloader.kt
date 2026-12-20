package com.chesstrainer.app.ai

import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

/**
 * Downloads a model over HTTPS into a ".part" file, continuing where an earlier attempt stopped,
 * and renames it once the whole file has arrived. Call from a background dispatcher.
 *
 * @param open opens a connection; replaced in tests.
 */
class ModelDownloader(private val open: (URL) -> HttpURLConnection = ::openHttps) {

    /** @param onProgress downloaded and total bytes, at most every [PROGRESS_STEP] bytes. */
    suspend fun download(url: String, partial: File, target: File, onProgress: (Long, Long) -> Unit) {
        partial.parentFile?.mkdirs()
        val already = partial.takeIf { it.isFile }?.length() ?: 0L
        val connection = open(URL(url)).apply {
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            if (already > 0) setRequestProperty("Range", "bytes=$already-")
        }
        try {
            val resumed = startOffset(connection, already)
            val total = totalBytes(connection, resumed)
            connection.inputStream.use { copy(it, partial, append = resumed > 0, resumed, total, onProgress) }
            finish(partial, target, total)
        } finally {
            connection.disconnect()
        }
    }

    /** Where the server's data starts: [already] when it honoured the range, 0 when it sent the whole file. */
    private fun startOffset(connection: HttpURLConnection, already: Long): Long = when (connection.responseCode) {
        HttpURLConnection.HTTP_PARTIAL -> already
        HttpURLConnection.HTTP_OK -> 0L
        HTTP_RANGE_NOT_SATISFIABLE -> throw IOException("The download could not be continued. Delete it and try again.")
        else -> throw IOException("The server answered ${connection.responseCode}.")
    }

    /** Whole file size from Content-Range ("bytes 100-999/1000") or Content-Length. */
    private fun totalBytes(connection: HttpURLConnection, offset: Long): Long {
        val range = connection.getHeaderField("Content-Range")?.substringAfterLast('/')?.toLongOrNull()
        val length = connection.contentLengthLong.takeIf { it > 0 }?.plus(offset)
        return range ?: length ?: throw IOException("The server did not say how big the model is.")
    }

    private suspend fun copy(
        input: InputStream,
        partial: File,
        append: Boolean,
        offset: Long,
        total: Long,
        onProgress: (Long, Long) -> Unit,
    ) {
        java.io.FileOutputStream(partial, append).use { output ->
            val buffer = ByteArray(BUFFER_SIZE)
            var done = offset
            var reported = done
            onProgress(done, total)
            while (true) {
                coroutineContext.ensureActive()
                val read = input.read(buffer)
                if (read < 0) break
                output.write(buffer, 0, read)
                done += read
                if (done - reported >= PROGRESS_STEP) {
                    onProgress(done, total)
                    reported = done
                }
            }
            onProgress(done, total)
        }
    }

    private fun finish(partial: File, target: File, total: Long) {
        val size = partial.length()
        if (size != total) {
            throw IOException(
                "The download stopped early ($size of $total bytes). Try again to continue.",
            )
        }
        target.delete()
        if (!partial.renameTo(target)) throw IOException("The downloaded model could not be saved.")
    }

    companion object {
        private const val TIMEOUT_MS = 30_000
        private const val BUFFER_SIZE = 64 * 1024
        private const val PROGRESS_STEP = 4L * 1024 * 1024
        private const val HTTP_RANGE_NOT_SATISFIABLE = 416

        /** Refuses anything but HTTPS, so the model cannot be swapped on the way. */
        fun openHttps(url: URL): HttpURLConnection {
            require(url.protocol == "https") { "Models are only downloaded over HTTPS" }
            return url.openConnection() as HttpURLConnection
        }
    }
}
