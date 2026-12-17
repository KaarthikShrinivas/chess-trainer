package com.chesstrainer.review

/**
 * How good a move was, best to worst. [symbol] is the short mark drawn on the board badge,
 * using standard chess annotation symbols where one exists.
 */
enum class MoveClass(val label: String, val symbol: String, val isError: Boolean = false) {
    BRILLIANT("Brilliant", "!!"),
    GREAT("Great", "!"),
    BEST("Best", "★"),
    EXCELLENT("Excellent", "+"),
    GOOD("Good", "✓"),
    BOOK("Book", "≡"),
    INACCURACY("Inaccuracy", "?!", isError = true),
    MISTAKE("Mistake", "?", isError = true),
    MISS("Miss", "×", isError = true),
    BLUNDER("Blunder", "??", isError = true),
}
