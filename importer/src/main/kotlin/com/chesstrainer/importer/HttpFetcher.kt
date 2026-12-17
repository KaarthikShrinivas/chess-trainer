package com.chesstrainer.importer

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI

/** A finished HTTP GET: status code and body text (empty for errors without a body). */
data class HttpResponse(val code: Int, val body: String)

/** Blocking HTTP GET, behind an interface so tests need no network. */
fun interface HttpFetcher {
    /** @throws IOException when the server can't be reached. */
    fun get(url: String): HttpResponse
}

/**
 * [HttpFetcher] on the JDK's HttpURLConnection (also on Android, so no extra library).
 * Sends a descriptive User-Agent, as the chess.com API asks clients to.
 */
class UrlConnectionFetcher(
    private val userAgent: String,
    private val timeoutMillis: Int = DEFAULT_TIMEOUT_MILLIS,
    private val maxBodyBytes: Int = DEFAULT_MAX_BODY_BYTES,
) : HttpFetcher {

    override fun get(url: String): HttpResponse {
        val connection = URI(url).toURL().openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = timeoutMillis
            connection.readTimeout = timeoutMillis
            connection.setRequestProperty("User-Agent", userAgent)
            connection.setRequestProperty("Accept", "application/json")
            val code = connection.responseCode
            val stream = if (code in SUCCESS) connection.inputStream else connection.errorStream
            val body = stream?.use { readLimited(it.readAtMost(maxBodyBytes)) }.orEmpty()
            return HttpResponse(code, body)
        } finally {
            connection.disconnect()
        }
    }

    private fun readLimited(bytes: ByteArray): String {
        if (bytes.size > maxBodyBytes) throw IOException("Response larger than $maxBodyBytes bytes")
        return bytes.toString(Charsets.UTF_8)
    }

    private companion object {
        const val DEFAULT_TIMEOUT_MILLIS = 15_000
        const val DEFAULT_MAX_BODY_BYTES = 20 * 1024 * 1024
        val SUCCESS = 200..299
    }
}
