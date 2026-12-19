package com.chesstrainer.importer

import com.chesstrainer.core.notation.Pgn
import com.chesstrainer.gamestore.ImportedGame
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/** A problem the user can act on, with a message ready to show. */
class ImportException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** Progress while importing: [games] found so far after checking [months] monthly archives. */
data class ImportProgress(val months: Int, val games: Int)

/**
 * Reads a player's recent games from the chess.com public API (no login, read-only):
 * the archive list, then monthly archives newest first, one request at a time as the API asks.
 * Only standard chess is returned; variants are skipped.
 */
class ChessComClient(private val fetcher: HttpFetcher, private val baseUrl: String = BASE_URL) {

    /**
     * Up to [limit] of [username]'s most recent games, newest first.
     * Blocking: call off the main thread.
     * @throws ImportException with a user-facing message.
     */
    fun recentGames(username: String, limit: Int, onProgress: (ImportProgress) -> Unit = {}): List<ImportedGame> {
        require(limit > 0) { "limit must be positive" }
        val name = validUsername(username)
        val archives = archiveUrls(name)
        val games = mutableListOf<ImportedGame>()
        for ((index, url) in archives.asReversed().take(MAX_MONTHS).withIndex()) {
            games += monthGames(url, name).take(limit - games.size)
            onProgress(ImportProgress(months = index + 1, games = games.size))
            if (games.size >= limit) break
        }
        return games
    }

    // ---- Requests ------------------------------------------------------------------------------

    private fun archiveUrls(name: String): List<String> {
        val json = fetchJson("$baseUrl/player/$name/games/archives", name)
        return json["archives"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty()
    }

    /** One month's standard games, newest first. */
    private fun monthGames(url: String, name: String): List<ImportedGame> {
        requireApiUrl(url)
        val games = fetchJson(url, name)["games"] as? JsonArray ?: return emptyList()
        return games.mapNotNull { (it as? JsonObject)?.let { game -> toImported(game, name) } }
            .sortedByDescending { it.playedAtMillis ?: 0L }
    }

    private fun toImported(game: JsonObject, name: String): ImportedGame? {
        if (game.text("rules") != STANDARD_RULES) return null
        val pgnText = game.text("pgn") ?: return null
        val pgn = Pgn.parse(pgnText).games.firstOrNull() ?: return null
        val endMillis = game["end_time"]?.jsonPrimitive?.longOrNull?.times(MILLIS_PER_SECOND)
        val timeControl = if (game.text("time_class") == DAILY_CLASS) {
            TimeControls.DAILY
        } else {
            game.text("time_control")?.let(TimeControls::normalise)
        }
        return PgnImporter.toImported(
            pgn = pgn,
            userName = name,
            sourceId = game.text("url") ?: game.text("uuid"),
            timeControl = timeControl,
            playedAtMillis = endMillis ?: PgnDates.playedAt(pgn.tags),
        )
    }

    private fun fetchJson(url: String, name: String): JsonObject {
        val response = try {
            fetcher.get(url)
        } catch (e: IOException) {
            throw ImportException(connectionProblem(e), e)
        }
        statusProblem(response.code, name)?.let { throw ImportException(it) }
        return parseJson(response.body)
    }

    /** User-facing message for a failed HTTP status; null when the request succeeded. */
    private fun statusProblem(code: Int, name: String): String? = when (code) {
        in HTTP_OK_RANGE -> null
        HTTP_NOT_FOUND, HTTP_GONE -> "No chess.com player named \"$name\"."
        HTTP_TOO_MANY_REQUESTS -> "chess.com is busy. Please try again in a minute."
        else -> "chess.com answered with an error ($code)."
    }

    private fun parseJson(body: String): JsonObject = try {
        JSON.parseToJsonElement(body).jsonObject
    } catch (e: SerializationException) {
        throw ImportException(UNREADABLE_DATA, e)
    } catch (e: IllegalArgumentException) {
        throw ImportException(UNREADABLE_DATA, e)
    }

    // ---- Checks --------------------------------------------------------------------------------

    private fun validUsername(input: String): String {
        val name = usernameFrom(input)
        if (!USERNAME.matches(name)) {
            throw ImportException(
                "Enter a chess.com username or profile link, e.g. \"hikaru\" or chess.com/member/hikaru.",
            )
        }
        return name
    }

    /** Archive links come from the server; only follow ones on the API itself. */
    private fun requireApiUrl(url: String) {
        if (!url.startsWith("$baseUrl/")) throw ImportException("chess.com sent an unexpected archive link.")
    }

    private fun JsonObject.text(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

    companion object {
        const val BASE_URL = "https://api.chess.com/pub"

        /**
         * The username in what the user typed: a plain name, "@name", or a profile link such as
         * "https://www.chess.com/member/Name" or "chess.com/stats/live/blitz/Name". Lower-cased.
         */
        fun usernameFrom(input: String): String {
            val text = input.trim().removePrefix("@").substringBefore('?').substringBefore('#').trimEnd('/')
            if (!text.contains("chess.com", ignoreCase = true)) return text.lowercase()
            return text.substringAfterLast('/').lowercase()
        }

        /** Names the actual failure, so a problem on the phone can be told apart from a bad username. */
        internal fun connectionProblem(e: IOException): String = when (e) {
            is UnknownHostException -> "Couldn't find chess.com. Check that the phone is online."
            is SocketTimeoutException -> "chess.com took too long to answer. Please try again."
            is SSLException -> "Secure connection to chess.com failed. Check the phone's date and time."
            else -> "Couldn't reach chess.com (${e.javaClass.simpleName}: ${e.message.orEmpty()})."
        }

        /** Stop after this many months even if fewer games were found (inactive accounts). */
        const val MAX_MONTHS = 24

        private const val STANDARD_RULES = "chess"
        private const val DAILY_CLASS = "daily"
        private const val MILLIS_PER_SECOND = 1000L
        private const val HTTP_NOT_FOUND = 404
        private const val HTTP_GONE = 410
        private const val HTTP_TOO_MANY_REQUESTS = 429
        private val HTTP_OK_RANGE = 200..299
        private const val UNREADABLE_DATA = "chess.com sent data the app couldn't read."
        private val USERNAME = Regex("""[a-z0-9_-]{2,30}""")
        private val JSON = Json { ignoreUnknownKeys = true }
    }
}
