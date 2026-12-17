package com.chesstrainer.app.feature.game

import java.util.Locale

/** What a player bar shows for one side's clock. */
data class ClockDisplay(val text: String, val isRunning: Boolean, val isLow: Boolean)

private const val MILLIS_PER_SECOND = 1000L
private const val SECONDS_PER_MINUTE = 60L
private const val TENTHS_BELOW_MILLIS = 20_000L
private const val LOW_TIME_MILLIS = 20_000L

/** Builds the display for [remainingMillis]: "m:ss", or "s.t" tenths under 20 seconds. */
fun clockDisplay(remainingMillis: Long, isRunning: Boolean): ClockDisplay =
    ClockDisplay(formatClock(remainingMillis), isRunning, isLow = remainingMillis < LOW_TIME_MILLIS)

fun formatClock(remainingMillis: Long): String {
    val millis = remainingMillis.coerceAtLeast(0)
    if (millis < TENTHS_BELOW_MILLIS) {
        val tenths = millis / 100
        return String.format(Locale.ROOT, "0:%02d.%d", tenths / 10, tenths % 10)
    }
    val totalSeconds = millis / MILLIS_PER_SECOND
    return String.format(Locale.ROOT, "%d:%02d", totalSeconds / SECONDS_PER_MINUTE, totalSeconds % SECONDS_PER_MINUTE)
}
