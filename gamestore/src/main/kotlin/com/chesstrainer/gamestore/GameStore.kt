package com.chesstrainer.gamestore

import com.chesstrainer.core.game.Game
import com.chesstrainer.core.game.GameResult
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.notation.Pgn
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Details saved with a game, beyond its moves. */
data class GameInfo(
    val white: String,
    val black: String,
    /** Side the user played, or null when the user played both (analysis board). */
    val userColor: Color?,
    /** e.g. "180+2" or "Daily"; null when untimed. */
    val timeControl: String? = null,
    /** Where an imported game came from (e.g. its chess.com link), used to skip duplicates. */
    val sourceId: String? = null,
)

/** A game from outside the app (PGN file, chess.com) waiting to be saved. */
data class ImportedGame(
    val game: Game,
    val info: GameInfo,
    val termination: String,
    /** When the game was played; null if unknown (then the import time is used). */
    val playedAtMillis: Long?,
)

/** What a batch import did. [tooOld] games were older than every kept game, so not kept. */
data class ImportOutcome(val added: Int, val alreadySaved: Int, val tooOld: Int)

/** A saved game as listed and loaded from the store. */
data class StoredGame(
    val id: String,
    /** When the game was played (import) or finished (in-app); games are ordered by it. */
    val playedAtMillis: Long,
    val info: GameInfo,
    val result: GameResult,
    /** Why the game ended, e.g. "Checkmate", "Time out". */
    val termination: String,
    val pgn: String,
    val hasReview: Boolean,
    /** A saved post-game tutor session exists. */
    val hasTutor: Boolean = false,
)

/** Other files kept next to a game and deleted with it. */
enum class ExtraFile(internal val suffix: String) {
    /** Unfinished review, so it can resume after the app is closed. */
    REVIEW_PROGRESS(".review.part"),

    /** Unfinished tutor study, likewise. */
    TUTOR_PROGRESS(".tutor.part"),

    /** Shallow review for the play style profile; never shown as the game's review. */
    QUICK_REVIEW(".quick"),
}

/**
 * Keeps the newest [capacity] games on disk, one PGN file each, plus an optional review file.
 * Saving a game beyond the limit deletes the oldest games together with their reviews, so the
 * space used stays bounded. File-based and pure Kotlin, so it is easy to test.
 *
 * Calls block on disk IO: run them off the main thread. Methods are synchronised, so one store
 * instance can be shared.
 */
class GameStore(
    private val directory: File,
    val capacity: Int = DEFAULT_CAPACITY,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    init {
        require(capacity >= 1) { "capacity must be >= 1" }
    }

    /** Last [list] result. This store is the only writer, so every write just clears it. */
    private var listCache: List<StoredGame>? = null

    /** Saves a game just finished in the app and trims the store to [capacity]. */
    @Synchronized
    fun save(game: Game, info: GameInfo, termination: String): StoredGame {
        ensureDirectory()
        listCache = null
        val stored = write(game, info, termination, playedAt = clock())
        prune()
        return stored
    }

    /**
     * Saves imported games, skipping ones already saved (same [GameInfo.sourceId]).
     * Games are ordered by when they were played, so only the newest [capacity] games overall
     * are kept: importing old games never pushes out newer ones.
     */
    @Synchronized
    fun saveAll(games: List<ImportedGame>): ImportOutcome {
        ensureDirectory()
        listCache = null
        val knownSources = gameIds().mapNotNull { readGame(it)?.info?.sourceId }.toMutableSet()
        val fallbackTime = clock()
        val writtenIds = mutableListOf<String>()
        var alreadySaved = 0
        games.forEach { imported ->
            val source = imported.info.sourceId
            if (source != null && !knownSources.add(source)) {
                alreadySaved++
                return@forEach
            }
            val playedAt = imported.playedAtMillis ?: fallbackTime
            writtenIds += write(imported.game, imported.info, imported.termination, playedAt).id
        }
        prune()
        val kept = gameIds().toSet()
        val added = writtenIds.count { it in kept }
        return ImportOutcome(added = added, alreadySaved = alreadySaved, tooOld = writtenIds.size - added)
    }

    /** All saved games, newest first. Unreadable files are skipped. */
    @Synchronized
    fun list(): List<StoredGame> =
        listCache ?: gameIds().sortedDescending().mapNotNull(::readGame).also { listCache = it }

    @Synchronized
    fun load(id: String): StoredGame? = if (isValidId(id)) readGame(id) else null

    /** Stores review data for a saved game; false (nothing written) when the game no longer exists. */
    @Synchronized
    fun saveReview(id: String, review: String): Boolean = saveSidecar(id, REVIEW_SUFFIX, review)

    @Synchronized
    fun loadReview(id: String): String? = loadSidecar(id, REVIEW_SUFFIX)

    /** Stores the post-game tutor session for a saved game; false when the game no longer exists. */
    @Synchronized
    fun saveTutor(id: String, tutor: String): Boolean = saveSidecar(id, TUTOR_SUFFIX, tutor)

    @Synchronized
    fun loadTutor(id: String): String? = loadSidecar(id, TUTOR_SUFFIX)

    /** Saves an [ExtraFile] for a game; false when the game is gone. */
    @Synchronized
    fun saveExtra(id: String, kind: ExtraFile, text: String): Boolean = saveSidecar(id, kind.suffix, text)

    @Synchronized
    fun loadExtra(id: String, kind: ExtraFile): String? = loadSidecar(id, kind.suffix)

    /** Deletes an [ExtraFile], once it is no longer needed. */
    @Synchronized
    fun deleteExtra(id: String, kind: ExtraFile) {
        if (isValidId(id)) sidecarFile(id, kind.suffix).delete()
    }

    @Synchronized
    fun delete(id: String) {
        if (!isValidId(id)) return
        listCache = null
        pgnFile(id).delete()
        deleteSidecars(id)
    }

    // ---- Internals -----------------------------------------------------------------------------

    private fun write(game: Game, info: GameInfo, termination: String, playedAt: Long): StoredGame {
        val id = newId(playedAt)
        val pgn = Pgn.write(game, tagsFor(info, playedAt, termination))
        AtomicFile.write(pgnFile(id), pgn)
        return StoredGame(id, playedAt, info, game.result, termination, pgn, hasReview = false)
    }

    private fun saveSidecar(id: String, suffix: String, text: String): Boolean {
        if (!isValidId(id) || !pgnFile(id).exists()) return false
        // Only review and tutor files show in the list; extra files are rewritten often (progress).
        if (suffix == REVIEW_SUFFIX || suffix == TUTOR_SUFFIX) listCache = null
        AtomicFile.write(sidecarFile(id, suffix), text)
        return true
    }

    private fun loadSidecar(id: String, suffix: String): String? = sidecarFile(id, suffix)
        .takeIf { isValidId(id) && it.exists() }
        ?.let { runCatching { it.readText() }.getOrNull() }

    private fun deleteSidecars(id: String) = SIDECAR_SUFFIXES.forEach { sidecarFile(id, it).delete() }

    /** Deletes the oldest games beyond capacity, review and tutor files whose game is gone, and leftover temp files. */
    private fun prune() {
        gameIds().sortedDescending().drop(capacity).forEach { id ->
            pgnFile(id).delete()
            deleteSidecars(id)
        }
        val ids = gameIds().toSet()
        SIDECAR_SUFFIXES.forEach { suffix ->
            directory.listFiles { f -> f.name.endsWith(suffix) }
                ?.filter { it.name.removeSuffix(suffix) !in ids }
                ?.forEach { it.delete() }
        }
        directory.listFiles { f -> f.name.endsWith(AtomicFile.TEMP_SUFFIX) }?.forEach { it.delete() }
    }

    private fun gameIds(): List<String> = directory.listFiles { f -> f.isFile && f.name.endsWith(PGN_SUFFIX) }
        ?.map { it.name.removeSuffix(PGN_SUFFIX) }
        ?.filter(::isValidId)
        .orEmpty()

    /** Reads the tags only (no move replay), so listing many games stays fast. */
    private fun readGame(id: String): StoredGame? {
        val text = runCatching { pgnFile(id).readText() }.getOrNull() ?: return null
        val tags = Pgn.parseHeaders(text).takeIf { it.isNotEmpty() } ?: return null
        val info = GameInfo(
            white = tags["White"] ?: "?",
            black = tags["Black"] ?: "?",
            userColor = tags[TAG_USER_COLOR]?.let { name -> Color.entries.firstOrNull { it.name == name } },
            timeControl = tags["TimeControl"]?.takeUnless { it == "-" },
            sourceId = tags[TAG_SOURCE],
        )
        return StoredGame(
            id = id,
            playedAtMillis = (tags[TAG_PLAYED_AT] ?: tags[TAG_PLAYED_AT_OLD])?.toLongOrNull() ?: 0L,
            info = info,
            result = tags["Result"]?.let(GameResult::fromPgnToken) ?: GameResult.UNKNOWN,
            termination = tags["Termination"] ?: "",
            pgn = text,
            hasReview = sidecarFile(id, REVIEW_SUFFIX).exists(),
            hasTutor = sidecarFile(id, TUTOR_SUFFIX).exists(),
        )
    }

    private fun tagsFor(info: GameInfo, playedAt: Long, termination: String): Map<String, String> = buildMap {
        put("Event", "Chess Trainer game")
        put("Site", "Chess Trainer app")
        put("Date", PGN_DATE.get().format(Date(playedAt)))
        put("White", info.white)
        put("Black", info.black)
        put("TimeControl", info.timeControl ?: "-")
        put("Termination", termination)
        put(TAG_PLAYED_AT, playedAt.toString())
        info.userColor?.let { put(TAG_USER_COLOR, it.name) }
        info.sourceId?.let { put(TAG_SOURCE, it) }
    }

    /** Sortable id: play time, zero-padded, plus a counter so two games in one millisecond differ. */
    private fun newId(playedAt: Long): String {
        var counter = 0
        while (true) {
            val id = "%015d-%02d".format(Locale.ROOT, playedAt.coerceAtLeast(0), counter)
            if (!pgnFile(id).exists()) return id
            counter++
        }
    }

    private fun isValidId(id: String): Boolean = ID_PATTERN.matches(id)

    private fun pgnFile(id: String) = File(directory, id + PGN_SUFFIX)

    private fun sidecarFile(id: String, suffix: String) = File(directory, id + suffix)

    private fun ensureDirectory() {
        if (!directory.isDirectory && !directory.mkdirs()) throw IOException("Cannot create $directory")
    }

    companion object {
        const val DEFAULT_CAPACITY = 100
        private const val PGN_SUFFIX = ".pgn"
        private const val REVIEW_SUFFIX = ".review"
        private const val TUTOR_SUFFIX = ".tutor"

        /** Files stored next to a game's PGN; deleted with it. */
        private val SIDECAR_SUFFIXES = listOf(REVIEW_SUFFIX, TUTOR_SUFFIX) + ExtraFile.entries.map { it.suffix }
        private const val TAG_PLAYED_AT = "PlayedAt"

        /** Tag used by earlier versions for the same value; still read so their games keep their order. */
        private const val TAG_PLAYED_AT_OLD = "SavedAt"
        private const val TAG_SOURCE = "Source"
        private const val TAG_USER_COLOR = "UserColor"
        private val ID_PATTERN = Regex("""\d{15}-\d{2,}""")
        private val PGN_DATE = ThreadLocal.withInitial {
            SimpleDateFormat("yyyy.MM.dd", Locale.ROOT).apply { timeZone = TimeZone.getDefault() }
        }
    }
}
