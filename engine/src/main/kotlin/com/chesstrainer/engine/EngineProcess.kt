package com.chesstrainer.engine

import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.Closeable
import java.io.File
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.concurrent.TimeUnit

/** A running engine that accepts text commands and produces text lines. */
interface EngineProcess : Closeable {

    /** Sends one command line. Throws [IOException] if the process has gone away. */
    fun send(command: String)

    /** Blocks until the next output line; null once the process has ended. */
    fun readLine(): String?
}

/** An engine executable started with [ProcessBuilder]. */
class NativeEngineProcess(executable: File, workingDirectory: File? = null) : EngineProcess {

    private val process: Process
    private val writer: BufferedWriter
    private val reader: BufferedReader

    init {
        require(executable.isFile) { "Engine executable not found: $executable" }
        process = ProcessBuilder(executable.absolutePath)
            .directory(workingDirectory)
            .redirectErrorStream(true)
            .start()
        writer = BufferedWriter(OutputStreamWriter(process.outputStream, Charsets.US_ASCII))
        reader = BufferedReader(InputStreamReader(process.inputStream, Charsets.US_ASCII))
    }

    @Synchronized
    override fun send(command: String) {
        writer.write(command)
        writer.newLine()
        writer.flush()
    }

    override fun readLine(): String? = try {
        reader.readLine()
    } catch (ignored: IOException) {
        null // The engine's output closed (it exited or was stopped): same as end of stream.
    }

    override fun close() {
        runCatching { send("quit") }
        if (!process.waitFor(QUIT_GRACE_MS, TimeUnit.MILLISECONDS)) process.destroyForcibly()
        runCatching { writer.close() }
        runCatching { reader.close() }
    }

    private companion object {
        const val QUIT_GRACE_MS = 500L
    }
}
