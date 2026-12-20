package com.chesstrainer.engine

/** Evaluation from the side to move's point of view, as reported by UCI. */
sealed interface EngineScore : Comparable<EngineScore> {

    /** Comparable value in centipawns; mates map to very large values, shorter mates being larger. */
    val centipawns: Int

    data class Centipawns(val value: Int) : EngineScore {
        override val centipawns: Int get() = value
    }

    /** Mate in [moves] moves; negative when the side to move gets mated. */
    data class Mate(val moves: Int) : EngineScore {
        override val centipawns: Int
            get() = if (moves >= 0) MATE_VALUE - moves else -MATE_VALUE - moves
    }

    override fun compareTo(other: EngineScore): Int = centipawns.compareTo(other.centipawns)

    /** Compact text form for saving: "cp:35" or "mate:-3". Read back with [parse]. */
    fun toText(): String = when (this) {
        is Centipawns -> "cp:$value"
        is Mate -> "mate:$moves"
    }

    companion object {
        const val MATE_VALUE = 100_000

        /** Reads the form written by [toText]; null when [text] is not valid. */
        fun parse(text: String): EngineScore? {
            val value = text.substringAfter(':').toIntOrNull() ?: return null
            return when (text.substringBefore(':')) {
                "cp" -> Centipawns(value)
                "mate" -> Mate(value)
                else -> null
            }
        }
    }
}
