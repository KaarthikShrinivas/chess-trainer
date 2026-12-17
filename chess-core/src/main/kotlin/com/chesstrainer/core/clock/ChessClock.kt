package com.chesstrainer.core.clock

import com.chesstrainer.core.model.Color

/**
 * Immutable two-sided game clock. Time is passed in explicitly (milliseconds from any monotonic
 * source), so the clock is easy to test and never reads the system time itself.
 *
 * The clock starts after White's first move, so neither side loses time before the game begins.
 */
data class ChessClock private constructor(
    val control: TimeControl,
    private val whiteMillis: Long,
    private val blackMillis: Long,
    /** Side whose time is running, or null when stopped. */
    val running: Color?,
    private val turnStartedAt: Long,
) {
    /** Time left for [color] at [now], never negative. */
    fun remaining(color: Color, now: Long): Long {
        val stored = if (color == Color.WHITE) whiteMillis else blackMillis
        val elapsed = if (running == color) (now - turnStartedAt).coerceAtLeast(0) else 0
        return (stored - elapsed).coerceAtLeast(0)
    }

    /** The side whose time ran out at [now], or null. */
    fun flagged(now: Long): Color? = running?.takeIf { remaining(it, now) == 0L }

    /**
     * Records that [mover] has just moved at [now]: their time is charged, the increment is added
     * if their clock was running, and the opponent's clock starts.
     */
    fun afterMove(mover: Color, now: Long): ChessClock {
        val charged = if (running == mover) withStored(mover, remaining(mover, now) + control.incrementMillis) else this
        return charged.copy(running = mover.opposite, turnStartedAt = now)
    }

    /** Freezes both clocks at [now], e.g. when the game ends. */
    fun stop(now: Long): ChessClock {
        val side = running ?: return this
        return withStored(side, remaining(side, now)).copy(running = null)
    }

    private fun withStored(color: Color, millis: Long): ChessClock =
        if (color == Color.WHITE) copy(whiteMillis = millis) else copy(blackMillis = millis)

    companion object {
        /** A stopped clock with full time for both sides. */
        fun start(control: TimeControl): ChessClock =
            ChessClock(control, control.initialMillis, control.initialMillis, running = null, turnStartedAt = 0)
    }
}
