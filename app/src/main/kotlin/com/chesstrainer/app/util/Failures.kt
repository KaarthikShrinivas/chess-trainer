package com.chesstrainer.app.util

import kotlinx.coroutines.CancellationException

/**
 * Like [runCatching], but lets coroutine cancellation through, so a cancelled job stops instead
 * of being reported as a failure. Only [Exception]s are caught; errors still crash.
 */
@Suppress("TooGenericExceptionCaught") // Deliberate: this is the one place that turns any failure into a Result.
inline fun <T> runCatchingCancellable(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Result.failure(e)
}

/** Short text for showing a failure to the user. */
val Throwable.userMessage: String
    get() = message ?: javaClass.simpleName
