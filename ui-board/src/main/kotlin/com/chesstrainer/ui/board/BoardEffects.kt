package com.chesstrainer.ui.board

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.chesstrainer.core.model.Square

/*
 * One-shot board effects. Each animates once when its subject changes, then rests, so the board
 * is not redrawn continuously.
 */

private const val GLOW_FLASH_MS = 180
private const val GLOW_SETTLE_MS = 420
private const val GLOW_REST = 0.75f
private const val GLOW_RADIUS = 0.75f

/** Scale 0..1(+overshoot) that springs in whenever [key] changes: used for the review badge. */
@Composable
internal fun rememberPopScale(key: Any?): Float {
    val scale = remember(key) { Animatable(if (key == null) 1f else 0f) }
    LaunchedEffect(key) {
        scale.animateTo(
            1f,
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        )
    }
    return scale.value
}

/** Glow strength for a king in check: flashes bright when check appears, then settles. */
@Composable
internal fun rememberCheckGlow(checkedKing: Square?): Float {
    val glow = remember(checkedKing) { Animatable(0f) }
    LaunchedEffect(checkedKing) {
        if (checkedKing == null) return@LaunchedEffect
        glow.animateTo(1f, tween(GLOW_FLASH_MS))
        glow.animateTo(GLOW_REST, tween(GLOW_SETTLE_MS))
    }
    return glow.value
}

/** Soft red glow centred on the checked king's square, stronger in the middle. */
internal fun DrawScope.drawCheckGlow(center: Offset, cell: Float, color: Color, strength: Float) {
    if (strength <= 0f) return
    val radius = cell * GLOW_RADIUS
    val brush = Brush.radialGradient(
        colors = listOf(color.copy(alpha = color.alpha * strength), color.copy(alpha = 0f)),
        center = center,
        radius = radius,
    )
    drawCircle(brush, radius, center)
}
