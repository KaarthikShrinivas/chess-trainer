package com.chesstrainer.core.clock

/** Speed groups used to label time controls, from fastest to slowest. */
enum class TimeCategory(val label: String) {
    BULLET("Bullet"),
    BLITZ("Blitz"),
    RAPID("Rapid"),
}

/**
 * Starting time per side plus a Fischer increment added after each move.
 *
 * @property id stable text form, e.g. "3+2", used in navigation routes.
 */
data class TimeControl(val initialSeconds: Int, val incrementSeconds: Int = 0) {
    init {
        require(initialSeconds > 0) { "initialSeconds must be > 0" }
        require(incrementSeconds >= 0) { "incrementSeconds must be >= 0" }
    }

    val id: String get() = "$initialSeconds+$incrementSeconds"

    val initialMillis: Long get() = initialSeconds * MILLIS_PER_SECOND

    val incrementMillis: Long get() = incrementSeconds * MILLIS_PER_SECOND

    /** "3 min" without increment, "3 | 2" with one; under a minute: "30 sec". */
    val label: String
        get() {
            if (initialSeconds < SECONDS_PER_MINUTE && incrementSeconds == 0) return "$initialSeconds sec"
            val minutes = initialSeconds / SECONDS_PER_MINUTE
            return if (incrementSeconds == 0) "$minutes min" else "$minutes | $incrementSeconds"
        }

    /** Grouped by the expected length of a 40-move game, the usual online convention. */
    val category: TimeCategory
        get() {
            val expectedSeconds = initialSeconds + EXPECTED_MOVES * incrementSeconds
            return when {
                expectedSeconds < BLITZ_FROM_SECONDS -> TimeCategory.BULLET
                expectedSeconds < RAPID_FROM_SECONDS -> TimeCategory.BLITZ
                else -> TimeCategory.RAPID
            }
        }

    companion object {
        private const val MILLIS_PER_SECOND = 1000L
        private const val SECONDS_PER_MINUTE = 60
        private const val EXPECTED_MOVES = 40
        private const val BLITZ_FROM_SECONDS = 3 * 60
        private const val RAPID_FROM_SECONDS = 10 * 60

        /** Parses an [id]; null when malformed or out of range. */
        fun parse(id: String): TimeControl? {
            val parts = id.split('+')
            if (parts.size != 2) return null
            val initial = parts[0].toIntOrNull() ?: return null
            val increment = parts[1].toIntOrNull() ?: return null
            if (initial <= 0 || increment < 0) return null
            return TimeControl(initial, increment)
        }
    }
}

/** The time controls offered in the app, fastest first. */
object TimeControls {
    private fun minutes(minutes: Int, increment: Int = 0) = TimeControl(minutes * SECONDS_PER_MINUTE, increment)

    private const val SECONDS_PER_MINUTE = 60

    val all: List<TimeControl> = listOf(
        minutes(1), minutes(1, 1), minutes(2, 1),
        minutes(3), minutes(3, 2), minutes(5), minutes(5, 5),
        minutes(10), minutes(10, 5), minutes(15, 10), minutes(30),
    )

    val byCategory: Map<TimeCategory, List<TimeControl>> = all.groupBy { it.category }
}
