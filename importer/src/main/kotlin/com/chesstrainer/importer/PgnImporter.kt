package com.chesstrainer.importer

import com.chesstrainer.core.game.Game
import com.chesstrainer.core.game.GameResult
import com.chesstrainer.core.game.label
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.notation.Pgn
import com.chesstrainer.core.notation.PgnGame
import com.chesstrainer.gamestore.GameInfo
import com.chesstrainer.gamestore.ImportedGame
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** Games read from a PGN text, plus how many were left out and why. */
data class PgnBatch(val games: List<ImportedGame>, val unreadable: Int, val notStandard: Int)

/** Turns PGN text (one file, many games) into games ready for the store. Pure and stateless. */
object PgnImporter {

    private const val VARIANT_TAG = "Variant"
    private const val STANDARD_VARIANT = "Standard"

    /** Termination tag values that say nothing more than the moves do. */
    private val GENERIC_TERMINATIONS = setOf("", "Normal", "Unterminated", "?")

    /**
     * @param userName the user's name in these games; matched case-insensitively against the
     * White and Black tags to know which side was theirs. Null or blank: side unknown.
     */
    fun read(text: String, userName: String?): PgnBatch {
        val parsed = Pgn.parse(text)
        val (standard, variants) = parsed.games.partition(::isStandardChess)
        return PgnBatch(
            games = standard.map { toImported(it, userName, sourceId = null) },
            unreadable = parsed.errors.size,
            notStandard = variants.size,
        )
    }

    /** One parsed game as an [ImportedGame]. [sourceId] identifies it for duplicate checks. */
    internal fun toImported(
        pgn: PgnGame,
        userName: String?,
        sourceId: String?,
        timeControl: String? = pgn.tags["TimeControl"]?.let(TimeControls::normalise),
        playedAtMillis: Long? = PgnDates.playedAt(pgn.tags),
    ): ImportedGame {
        val game = finish(pgn.toGame(), pgn.result, pgn.tags["Termination"])
        val white = pgn.tags["White"].orEmpty().ifBlank { "White" }
        val black = pgn.tags["Black"].orEmpty().ifBlank { "Black" }
        val info = GameInfo(
            white = white,
            black = black,
            userColor = userColor(white, black, userName),
            timeControl = timeControl,
            sourceId = sourceId,
        )
        return ImportedGame(game, info, termination(game, pgn.tags["Termination"]), playedAtMillis)
    }

    private fun isStandardChess(game: PgnGame): Boolean =
        game.tags[VARIANT_TAG]?.let { it.equals(STANDARD_VARIANT, ignoreCase = true) } ?: true

    private fun userColor(white: String, black: String, userName: String?): Color? {
        val name = userName?.trim().orEmpty()
        return when {
            name.isEmpty() -> null
            white.equals(name, ignoreCase = true) -> Color.WHITE
            black.equals(name, ignoreCase = true) -> Color.BLACK
            else -> null
        }
    }

    /**
     * The moves alone only show checkmate and rule draws. When the PGN result says more
     * (resignation, time, agreed draw), end the game the same way so the result is kept.
     */
    internal fun finish(game: Game, result: GameResult, termination: String?): Game {
        if (game.isOver || result == GameResult.UNKNOWN) return game
        val onTime = termination?.contains("time", ignoreCase = true) == true
        return when (result) {
            GameResult.WHITE_WINS -> if (onTime) game.timeout(Color.BLACK) else game.resign(Color.BLACK)
            GameResult.BLACK_WINS -> if (onTime) game.timeout(Color.WHITE) else game.resign(Color.WHITE)
            GameResult.DRAW -> game.agreeDraw()
            GameResult.UNKNOWN -> game
        }
    }

    /** The source's own wording when it is specific ("Hikaru won on time"), else our label. */
    private fun termination(game: Game, tag: String?): String =
        tag?.trim()?.takeUnless { it in GENERIC_TERMINATIONS } ?: game.status.label
}

/** Time control strings from other sites, in the form the app shows ("180+2"). */
internal object TimeControls {
    private val SECONDS_ONLY = Regex("""\d+""")
    private val WITH_INCREMENT = Regex("""\d+\+\d+""")
    const val DAILY = "Daily"

    /** "600" -> "600+0"; "180+2" unchanged; "1/86400" (correspondence) -> "Daily"; "-" -> null. */
    fun normalise(raw: String): String? {
        val value = raw.trim()
        return when {
            value.isEmpty() || value == "-" || value == "?" -> null
            SECONDS_ONLY.matches(value) -> "$value+0"
            WITH_INCREMENT.matches(value) -> value
            value.contains('/') -> DAILY
            else -> null
        }
    }
}

/** Reads when a game was played from its PGN date tags. */
internal object PgnDates {
    private const val DATE_PATTERN = "yyyy.MM.dd"
    private const val DATE_TIME_PATTERN = "yyyy.MM.dd HH:mm:ss"

    /** UTCDate + UTCTime when present (chess.com, lichess), else Date at midnight UTC; null if unknown. */
    fun playedAt(tags: Map<String, String>): Long? {
        val date = tags["UTCDate"] ?: tags["Date"] ?: return null
        val time = tags["UTCTime"]
        return if (time != null) parse("$date $time", DATE_TIME_PATTERN) ?: parse(date, DATE_PATTERN)
        else parse(date, DATE_PATTERN)
    }

    private fun parse(text: String, pattern: String): Long? {
        if ('?' in text) return null
        val format = SimpleDateFormat(pattern, Locale.ROOT).apply {
            timeZone = TimeZone.getTimeZone("UTC")
            isLenient = false
        }
        return try {
            format.parse(text)?.time
        } catch (e: ParseException) {
            null
        }
    }
}
