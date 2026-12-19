package com.chesstrainer.core.notation

import com.chesstrainer.core.game.Game
import com.chesstrainer.core.game.GameResult
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.position.FenException
import com.chesstrainer.core.position.Position

/** One game read from PGN: tags, main-line moves, and comments keyed by ply (1 = first move). */
data class PgnGame(
    val tags: Map<String, String>,
    val startPosition: Position,
    val moves: List<Move>,
    val sanMoves: List<String>,
    val result: GameResult,
    val comments: Map<Int, String>,
) {
    /**
     * Replays the moves into a [Game]. The moves alone only show checkmate and rule draws, so when
     * the Result tag says more (resignation, time, agreed draw) the game is ended the same way.
     */
    fun toGame(): Game = finish(moves.fold(Game.new(startPosition)) { game, move -> game.play(move) })

    private fun finish(game: Game): Game {
        if (game.isOver || result == GameResult.UNKNOWN) return game
        val onTime = tags["Termination"]?.contains("time", ignoreCase = true) == true
        return when (result) {
            GameResult.WHITE_WINS -> if (onTime) game.timeout(Color.BLACK) else game.resign(Color.BLACK)
            GameResult.BLACK_WINS -> if (onTime) game.timeout(Color.WHITE) else game.resign(Color.WHITE)
            GameResult.DRAW -> game.agreeDraw()
            GameResult.UNKNOWN -> game
        }
    }

    /** Clock left after each ply, in seconds, from "[%clk h:mm:ss]" comments; null where absent. */
    fun clockSeconds(): List<Int?> = (1..moves.size).map { ply -> comments[ply]?.let(Pgn::parseClock) }
}

/** A game that could not be read, with its position in the file. */
data class PgnError(val gameIndex: Int, val message: String)

data class PgnParseResult(val games: List<PgnGame>, val errors: List<PgnError>)

/** PGN reader and writer. Reading never throws; broken games are reported in [PgnParseResult.errors]. */
object Pgn {

    private val CLOCK = Regex("""\[%clk\s+(\d+):(\d{1,2}):(\d{1,2})(?:\.\d+)?]""")
    private val TAG = Regex("""^\[\s*(\w+)\s+"((?:[^"\\]|\\.)*)"\s*]$""")
    private val MOVE_NUMBER = Regex("""^\d+\.+""")
    private val SEVEN_TAG_ROSTER = listOf("Event", "Site", "Date", "Round", "White", "Black", "Result")
    private const val LINE_WIDTH = 80
    private const val BYTE_ORDER_MARK = "\uFEFF"
    private const val SECONDS_PER_MINUTE = 60
    private const val SECONDS_PER_HOUR = 3600

    // ---- Reading -------------------------------------------------------------------------------

    fun parse(text: String): PgnParseResult {
        val games = mutableListOf<PgnGame>()
        val errors = mutableListOf<PgnError>()
        splitGames(text).forEachIndexed { index, raw ->
            runCatching { parseGame(raw) }
                .onSuccess { games.add(it) }
                .onFailure { errors.add(PgnError(index, it.message ?: it.javaClass.simpleName)) }
        }
        return PgnParseResult(games, errors)
    }

    /**
     * Tags of the first game only, without replaying its moves: much cheaper than [parse] when
     * only names, dates and the result are needed (e.g. listing saved games).
     */
    fun parseHeaders(text: String): Map<String, String> = parseTags(
        text.removePrefix(BYTE_ORDER_MARK).lineSequence()
            .map { it.trim() }
            .dropWhile { it.isEmpty() }
            .takeWhile { it.startsWith("[") }
            .toList(),
    )

    internal fun parseClock(comment: String): Int? {
        val match = CLOCK.find(comment) ?: return null
        val (h, m, s) = match.destructured
        return h.toInt() * SECONDS_PER_HOUR + m.toInt() * SECONDS_PER_MINUTE + s.toInt()
    }

    /** Raw text of one game: its tag lines and movetext. */
    private data class RawGame(val tagLines: List<String>, val movetext: String)

    private fun splitGames(text: String): List<RawGame> {
        val games = mutableListOf<RawGame>()
        var tags = mutableListOf<String>()
        val movetext = StringBuilder()

        fun flush() {
            if (tags.isNotEmpty() || movetext.isNotBlank()) games.add(RawGame(tags, movetext.toString()))
            tags = mutableListOf()
            movetext.clear()
        }

        text.removePrefix(BYTE_ORDER_MARK).replace("\r\n", "\n").lines().forEach { rawLine ->
            val line = rawLine.trim()
            val isTag = line.startsWith("[") && TAG.matches(line)
            when {
                line.startsWith("%") -> Unit // escape line, ignored by spec

                isTag && movetext.isNotBlank() -> {
                    flush()
                    tags.add(line)
                }

                isTag -> tags.add(line)

                else -> movetext.append(rawLine).append('\n')
            }
        }
        flush()
        return games
    }

    private fun parseGame(raw: RawGame): PgnGame {
        val tags = parseTags(raw.tagLines)
        val start = startPosition(tags)
        val tokens = tokenize(raw.movetext)

        var position = start
        val moves = mutableListOf<Move>()
        val sans = mutableListOf<String>()
        val comments = mutableMapOf<Int, String>()
        var result = GameResult.fromPgnToken(tags["Result"] ?: "*") ?: GameResult.UNKNOWN

        for (token in tokens) {
            when (token) {
                is Token.Comment -> comments.merge(moves.size, token.text) { a, b -> "$a $b" }

                is Token.Result -> result = token.result

                is Token.SanMove -> {
                    val move = San.parse(position, token.text)
                        ?: error("Illegal or unreadable move '${token.text}' at ply ${moves.size + 1}")
                    sans.add(San.write(position, move))
                    position = position.play(move)
                    moves.add(move)
                }
            }
        }
        return PgnGame(tags, start, moves, sans, result, comments)
    }

    private fun parseTags(lines: List<String>): Map<String, String> {
        val tags = LinkedHashMap<String, String>()
        lines.forEach { line ->
            TAG.matchEntire(line)?.let { match ->
                val (name, value) = match.destructured
                tags[name] = value.replace("\\\"", "\"").replace("\\\\", "\\")
            }
        }
        return tags
    }

    private fun startPosition(tags: Map<String, String>): Position {
        val fen = tags["FEN"] ?: return Position.START
        return try {
            Position.fromFen(fen)
        } catch (e: FenException) {
            error("Bad FEN tag: ${e.message}")
        }
    }

    // ---- Tokenizer -----------------------------------------------------------------------------

    private sealed interface Token {
        data class SanMove(val text: String) : Token
        data class Comment(val text: String) : Token
        data class Result(val result: GameResult) : Token
    }

    @Suppress("CyclomaticComplexMethod")
    private fun tokenize(movetext: String): List<Token> {
        val tokens = mutableListOf<Token>()
        var i = 0
        var variationDepth = 0
        while (i < movetext.length) {
            val c = movetext[i]
            when {
                c == '{' -> {
                    val end = movetext.indexOf('}', i).let { if (it < 0) movetext.length else it }
                    if (variationDepth == 0) tokens.add(Token.Comment(movetext.substring(i + 1, end).trim()))
                    i = end + 1
                }

                c == ';' -> {
                    val end = movetext.indexOf('\n', i).let { if (it < 0) movetext.length else it }
                    if (variationDepth == 0) tokens.add(Token.Comment(movetext.substring(i + 1, end).trim()))
                    i = end + 1
                }

                c == '(' -> {
                    variationDepth++
                    i++
                }

                c == ')' -> {
                    variationDepth = maxOf(0, variationDepth - 1)
                    i++
                }

                c.isWhitespace() -> i++

                else -> {
                    var end = i
                    while (end < movetext.length && !movetext[end].isWhitespace() && movetext[end] !in "{}();") end++
                    if (variationDepth == 0) wordToken(movetext.substring(i, end))?.let(tokens::add)
                    i = end
                }
            }
        }
        return tokens
    }

    private fun wordToken(word: String): Token? {
        val result = GameResult.fromPgnToken(word)
        return when {
            result != null -> Token.Result(result)
            word.startsWith("$") -> null // NAG
            word == "e.p." -> null // optional en passant marker after a capture
            else -> word.replace(MOVE_NUMBER, "").takeIf { it.isNotEmpty() }?.let { Token.SanMove(it) }
        }
    }

    // ---- Writing -------------------------------------------------------------------------------

    /** Writes one game as PGN, with the seven tag roster first. */
    fun write(game: Game, tags: Map<String, String> = emptyMap()): String {
        val allTags = LinkedHashMap<String, String>()
        SEVEN_TAG_ROSTER.forEach { allTags[it] = tags[it] ?: defaultTag(it) }
        allTags["Result"] = game.result.pgnToken
        tags.filterKeys { it !in SEVEN_TAG_ROSTER }.forEach { (k, v) -> allTags[k] = v }
        if (game.startPosition != Position.START) {
            allTags["SetUp"] = "1"
            allTags["FEN"] = game.startPosition.toFen()
        }
        val header = allTags.entries.joinToString("\n") { (k, v) -> """[$k "${escape(v)}"]""" }
        return buildString {
            appendLine(header)
            appendLine()
            appendLine(wrap(movetextWords(game)))
        }
    }

    private fun movetextWords(game: Game): List<String> {
        val words = mutableListOf<String>()
        game.sanMoves.forEachIndexed { index, san ->
            val position = game.positionAt(index)
            val number = position.fullmoveNumber
            when {
                position.sideToMove == Color.WHITE -> words.add("$number.")
                index == 0 -> words.add("$number...")
            }
            words.add(san)
        }
        words.add(game.result.pgnToken)
        return words
    }

    private fun wrap(words: List<String>): String {
        val lines = mutableListOf(StringBuilder())
        words.forEach { word ->
            val line = lines.last()
            if (line.isNotEmpty() && line.length + 1 + word.length > LINE_WIDTH) {
                lines.add(StringBuilder(word))
            } else {
                if (line.isNotEmpty()) line.append(' ')
                line.append(word)
            }
        }
        return lines.joinToString("\n")
    }

    private fun defaultTag(name: String): String = when (name) {
        "Date" -> "????.??.??"
        "Result" -> "*"
        else -> "?"
    }

    private fun escape(value: String): String = value.replace("\\", "\\\\").replace("\"", "\\\"")
}
