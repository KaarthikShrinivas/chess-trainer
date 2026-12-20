package com.chesstrainer.app.ai

import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.test.runTest
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ModelDownloaderTest {

    private val model = ByteArray(300_000) { (it % 251).toByte() }
    private lateinit var server: HttpServer
    private lateinit var dir: File
    private var bytesToSend = model.size
    private val ranges = mutableListOf<String?>()

    @BeforeTest
    fun setUp() {
        dir = Files.createTempDirectory("models").toFile()
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/model") { exchange ->
                val range = exchange.requestHeaders.getFirst("Range").also { ranges += it }
                val start = range?.removePrefix("bytes=")?.removeSuffix("-")?.toInt() ?: 0
                val body = model.copyOfRange(start, model.size)
                if (range != null) {
                    exchange.responseHeaders.add("Content-Range", "bytes $start-${model.size - 1}/${model.size}")
                }
                exchange.sendResponseHeaders(if (range != null) 206 else 200, body.size.toLong())
                runCatching { exchange.responseBody.use { it.write(body, 0, minOf(body.size, bytesToSend)) } }
                exchange.close()
            }
            start()
        }
    }

    @AfterTest
    fun tearDown() {
        server.stop(0)
        dir.deleteRecursively()
    }

    private val url get() = "http://127.0.0.1:${server.address.port}/model"
    private val downloader = ModelDownloader { it.openConnection() as HttpURLConnection }
    private val partial get() = File(dir, "m.part")
    private val target get() = File(dir, "m")

    @Test
    fun downloadsTheWholeFile(): Unit = runTest {
        var last = 0L to 0L
        downloader.download(url, partial, target) { done, total -> last = done to total }
        assertContentEquals(model, target.readBytes())
        assertFalse(partial.exists())
        assertEquals(model.size.toLong() to model.size.toLong(), last)
    }

    @Test
    fun continuesAnInterruptedDownload(): Unit = runTest {
        partial.writeBytes(model.copyOfRange(0, 100_000))
        downloader.download(url, partial, target) { _, _ -> }
        assertEquals("bytes=100000-", ranges.single())
        assertContentEquals(model, target.readBytes())
    }

    @Test
    fun aCutConnectionKeepsThePartForLater(): Unit = runTest {
        bytesToSend = 50_000
        assertFailsWith<IOException> { downloader.download(url, partial, target) { _, _ -> } }
        assertFalse(target.exists())
        assertTrue(partial.length() in 1..model.size.toLong())
    }

    @Test
    fun onlyHttpsIsAllowedByDefault() {
        assertFailsWith<IllegalArgumentException> { ModelDownloader.openHttps(java.net.URL(url)) }
    }
}
