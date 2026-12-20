package com.chesstrainer.app.ai

import java.io.File
import java.security.MessageDigest

/**
 * Explanations the AI coach already wrote, on disk, keyed by the facts they explain, so a moment is only
 * ever written once per model: going through a game again costs no battery. Keeps the newest [maxEntries].
 */
class CoachNoteCache(private val directory: File, private val maxEntries: Int = DEFAULT_MAX_ENTRIES) {

    fun get(modelId: String, facts: List<String>): String? =
        file(modelId, facts).takeIf { it.isFile }?.let { runCatching { it.readText() }.getOrNull() }

    fun put(modelId: String, facts: List<String>, text: String) {
        directory.mkdirs()
        val target = file(modelId, facts)
        val temp = File(directory, target.name + TEMP_SUFFIX)
        temp.writeText(text)
        if (!temp.renameTo(target)) temp.delete()
        prune()
    }

    private fun prune() {
        val files = directory.listFiles { file -> file.name.endsWith(SUFFIX) }?.sortedBy { it.lastModified() } ?: return
        files.take((files.size - maxEntries).coerceAtLeast(0)).forEach { it.delete() }
    }

    private fun file(modelId: String, facts: List<String>): File = File(directory, key(modelId, facts) + SUFFIX)

    private fun key(modelId: String, facts: List<String>): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(modelId.toByteArray())
        facts.forEach {
            digest.update(0)
            digest.update(it.toByteArray())
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private companion object {
        const val SUFFIX = ".txt"
        const val TEMP_SUFFIX = ".tmp"
        const val DEFAULT_MAX_ENTRIES = 400
    }
}
