package com.chesstrainer.app.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.unit.IntOffset

/**
 * Screen-to-screen motion: the new screen fades in while sliding a short way from the right;
 * going back reverses it. Short and subtle, so navigation never feels slow.
 */
internal object ScreenTransitions {
    private const val DURATION_MS = 260
    private const val FADE_OUT_MS = 180

    /** Slide distance as a fraction of the screen width. */
    private const val SLIDE_DIVISOR = 10

    private val motion = tween<IntOffset>(DURATION_MS, easing = FastOutSlowInEasing)

    val enter: EnterTransition = fadeIn(tween(DURATION_MS)) + slideInHorizontally(motion) { it / SLIDE_DIVISOR }
    val exit: ExitTransition = fadeOut(tween(FADE_OUT_MS))
    val popEnter: EnterTransition = fadeIn(tween(DURATION_MS))
    val popExit: ExitTransition = fadeOut(tween(FADE_OUT_MS)) + slideOutHorizontally(motion) { it / SLIDE_DIVISOR }
}
