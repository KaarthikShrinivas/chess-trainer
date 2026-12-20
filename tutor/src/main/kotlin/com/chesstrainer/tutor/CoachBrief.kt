package com.chesstrainer.tutor

import kotlin.math.roundToInt

/**
 * Everything a language model may say about one moment, already checked by the engine and the board.
 * The model only puts these facts into a coach's words; it never decides what is true.
 *
 * @property facts one plain sentence per line, in the order a coach would use them.
 * @property allowedMoves every move (SAN, without + or #) the explanation may mention.
 * @property allowedSquares every square the explanation may mention.
 */
data class CoachBrief(val facts: List<String>, val allowedMoves: Set<String>, val allowedSquares: Set<String>) {

    companion object {
        fun of(moment: TutorMoment, notes: CoachNotes, hint: SpotHint): CoachBrief {
            val facts = BriefFacts.list(moment, notes, hint)
            val moves = buildSet {
                add(moment.review.san)
                addAll(moment.best.san)
                addAll(moment.reply.san)
                moment.threatLine?.let { addAll(it.san) }
                moment.opponentLast?.let { add(it.san) }
            }.map(CoachReplyCheck::bareSan).toSet()
            val squares = facts.flatMap { CoachReplyCheck.squaresIn(it) }.toSet() +
                moves.flatMap { CoachReplyCheck.squaresIn(it) }
            return CoachBrief(facts, moves, squares)
        }
    }
}

/** Builds the fact lines of a [CoachBrief]. */
private object BriefFacts {

    fun list(moment: TutorMoment, notes: CoachNotes, hint: SpotHint): List<String> {
        val review = moment.review
        val side = review.color.name.lowercase()
        return listOfNotNull(
            "The student played $side. This is move ${moment.before.fullmoveNumber}.",
            moment.opponentLast?.let { "The opponent's previous move was ${it.san}." },
            "The student played ${review.san}, rated ${review.moveClass.label.lowercase()}.",
            "Winning chances went from ${percent(review.winBefore)}% to ${percent(review.winAfter)}%.",
            notes.threat,
            "Why it was a problem: ${notes.whatWentWrong}",
            "The engine's best move was ${moment.best.san.first()}. Main line: ${Wording.line(moment.best)}.",
            "Why the best move works: ${withoutMainLine(notes.betterIdea)}",
            "The idea to learn: ${notes.guide.name}. ${notes.guide.idea}",
        ) + hint.clues.map { "Clue on the board: $it" } + "Habit to build: ${hint.habit}"
    }

    private fun percent(chance: Double): Int = (chance * PERCENT).roundToInt()

    /** The main line is already its own fact; repeating it only makes the model read (and pay for) more tokens. */
    private fun withoutMainLine(text: String): String = text.substringBefore(MAIN_LINE).trim()

    private const val PERCENT = 100
    private const val MAIN_LINE = " The main line runs "
}

/** The instructions and question sent to the on-device model. */
object CoachPrompt {

    val SYSTEM: String = """
        You are a warm, encouraging chess coach talking to your student after a game.
        You are given checked facts about one moment. Use only those facts.
        Never mention a move or a square that is not in the facts, and never invent variations.
        Speak directly to the student as "you". Write plain prose in three short paragraphs:
        1. What went wrong with their move, in one or two sentences.
        2. Why the better move works, as a coach would explain the idea, not just the moves.
        3. How they could have spotted it over the board: name the clues, then the habit.
        Keep it under 130 words. No lists, no headings, no markdown.
    """.trimIndent()

    /** The user turn for [brief]. Ends with Qwen3's switch that turns off its thinking output. */
    fun question(brief: CoachBrief): String = buildString {
        appendLine("Facts:")
        brief.facts.forEach { appendLine("- $it") }
        appendLine()
        append("Explain this moment to the student. /no_think")
    }
}

/**
 * Checks what the model wrote before the student sees it. Rejects text that names a move or square the
 * facts do not contain, that is too short or too long, or that is not English prose.
 */
object CoachReplyCheck {

    /** Cleaned text when it passes, null when the template explanation should be shown instead. */
    fun accept(raw: String, brief: CoachBrief): String? {
        val text = clean(raw)
        val passes = text.length in MIN_LENGTH..MAX_LENGTH &&
            isMostlyLatin(text) &&
            movesIn(text).all { it in brief.allowedMoves } &&
            squaresIn(text).all { it in brief.allowedSquares }
        return text.takeIf { passes }
    }

    /** Drops any thinking block and markdown symbols, and tidies white space. */
    fun clean(raw: String): String = raw
        .replace(THINK_BLOCK, "")
        .replace(MARKDOWN, "")
        .lines()
        .joinToString("\n") { it.trim() }
        .replace(BLANK_LINES, "\n\n")
        .trim()

    /** "Nxe5+" -> "Nxe5". */
    fun bareSan(san: String): String = san.trimEnd('+', '#', '!', '?')

    fun squaresIn(text: String): List<String> = SQUARE.findAll(text).map { it.value }.toList()

    /** Piece moves, captures and castling written in [text], without check marks. */
    fun movesIn(text: String): List<String> = MOVE.findAll(text).map { bareSan(it.value) }.toList()

    private fun isMostlyLatin(text: String): Boolean {
        val letters = text.filter { it.isLetter() }
        if (letters.isEmpty()) return false
        return letters.count { it in 'a'..'z' || it in 'A'..'Z' } >= letters.length * LATIN_SHARE
    }

    private const val MIN_LENGTH = 60
    private const val MAX_LENGTH = 1400
    private const val LATIN_SHARE = 0.97
    private val THINK_BLOCK = Regex("(?s)<think>.*?(</think>|$)")
    private val MARKDOWN = Regex("[*#`_]+(?=\\S)|(?<=\\S)[*`_]+")
    private val BLANK_LINES = Regex("\n{3,}")
    private val SQUARE = Regex("(?<![A-Za-z0-9])[a-h][1-8](?![0-9])")
    private val MOVE = Regex(
        "(?<![A-Za-z0-9])(O-O(-O)?|[KQRBN][a-h]?[1-8]?x?[a-h][1-8](=[QRBN])?|[a-h]x[a-h][1-8](=[QRBN])?)[+#]?",
    )
}
