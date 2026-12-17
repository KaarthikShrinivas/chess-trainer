package com.chesstrainer.importer

import java.io.ByteArrayOutputStream
import java.io.InputStream

/**
 * Reads up to [limit] + 1 bytes, so callers can tell "exactly at the limit" from "too large".
 * Written by hand because InputStream.readNBytes needs Android 13 (API 33); the app supports 10+.
 */
fun InputStream.readAtMost(limit: Int): ByteArray {
    require(limit >= 0) { "limit must be >= 0" }
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(BUFFER_SIZE)
    while (out.size() <= limit) {
        val wanted = minOf(buffer.size, limit + 1 - out.size())
        val read = read(buffer, 0, wanted)
        if (read < 0) break
        out.write(buffer, 0, read)
    }
    return out.toByteArray()
}

private const val BUFFER_SIZE = 8 * 1024
