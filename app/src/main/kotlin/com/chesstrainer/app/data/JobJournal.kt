package com.chesstrainer.app.data

import java.io.File

/**
 * A small file listing background jobs that have not finished, one line each, so they can be
 * restarted when the app opens again after Android closed it. Thread-safe; IO failures are
 * ignored (the journal only helps resuming, it is never needed for correctness).
 */
class JobJournal(private val file: File) {

    @Synchronized
    fun add(entry: String) {
        require('\n' !in entry) { "One line per job" }
        if (entry !in read()) write(read() + entry)
    }

    @Synchronized
    fun remove(entry: String) {
        val entries = read()
        if (entry in entries) write(entries - entry)
    }

    /** Unfinished jobs, oldest first. */
    @Synchronized
    fun entries(): List<String> = read()

    private fun read(): List<String> =
        runCatching { if (file.exists()) file.readLines().filter { it.isNotBlank() } else emptyList() }.getOrDefault(
            emptyList(),
        )

    private fun write(entries: List<String>) {
        runCatching {
            file.parentFile?.mkdirs()
            val temp = File(file.parentFile, file.name + ".tmp")
            temp.writeText(entries.joinToString("\n"))
            if (!temp.renameTo(file)) {
                file.delete()
                temp.renameTo(file)
            }
        }
    }
}
