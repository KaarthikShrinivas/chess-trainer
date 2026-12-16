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

    companion object {
        const val MATE_VALUE = 100_000
    }
}
