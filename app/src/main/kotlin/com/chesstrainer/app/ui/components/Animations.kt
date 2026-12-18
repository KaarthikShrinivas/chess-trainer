package com.chesstrainer.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalInspectionMode

private const val COUNT_UP_MS = 900

/**
 * A number that counts up from 0 to [target] when first shown, then eases to new targets.
 * Used for accuracy scores and trait bars. Previews and screenshots show the final value.
 */
@Composable
fun rememberCountUp(target: Float, durationMs: Int = COUNT_UP_MS): Float {
    if (LocalInspectionMode.current) return target
    val value = remember { Animatable(0f) }
    LaunchedEffect(target) { value.animateTo(target, tween(durationMs, easing = FastOutSlowInEasing)) }
    return value.value
}
