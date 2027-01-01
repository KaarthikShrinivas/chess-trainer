package com.chesstrainer.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/*
 * The app's own loading animation: a little rook running along a track.
 * Drawn with a Canvas (no image files), so it is original, crisp at any size and themeable.
 */

private const val STRIDE_MS = 420
private const val GROUND_MS = 700
private const val HOP_HEIGHT = 0.28f // of the rook's height
private const val LEAN_DEGREES = 8f
private const val SQUASH = 0.12f
private const val TRACK_HEIGHT = 6f // dp
private const val DASH_COUNT = 6
private val ROOK_SIZE = 40.dp

/**
 * Loader for long work such as game analysis.
 *
 * @param progress 0..1 when the amount of work is known: the rook runs along the track to show it.
 *   null when it is not known: the rook runs on the spot while the ground scrolls past.
 */
@Composable
fun RookLoader(progress: Float?, modifier: Modifier = Modifier, rookSize: Dp = ROOK_SIZE) {
    val stride by rememberStride()
    val ground by rememberGroundScroll()
    val shown by animateFloatAsState((progress ?: 0f).coerceIn(0f, 1f), tween(300), label = "rookProgress")
    val colors = MaterialTheme.colorScheme
    val rookColor = colors.primary
    val trackColor = colors.surfaceContainerHighest
    val fillColor = colors.primary.copy(alpha = 0.45f)
    val dustColor = colors.onSurfaceVariant
    Canvas(
        modifier
            .fillMaxWidth()
            .height(rookSize * (1 + HOP_HEIGHT) + TRACK_HEIGHT.dp * 2)
            .semantics {
                progressBarRangeInfo =
                    if (progress == null) {
                        ProgressBarRangeInfo.Indeterminate
                    } else {
                        ProgressBarRangeInfo(
                            shown,
                            0f..1f,
                        )
                    }
            },
    ) {
        val rookPx = rookSize.toPx()
        val trackPx = TRACK_HEIGHT.dp.toPx()
        val trackTop = size.height - trackPx
        val run = (size.width - rookPx).coerceAtLeast(0f)
        drawTrack(trackTop, trackPx, trackColor)
        if (progress != null) {
            drawRoundRect(
                fillColor,
                Offset(0f, trackTop),
                Size(run * shown + rookPx / 2, trackPx),
                CornerRadius(trackPx / 2),
            )
        } else {
            drawGroundDashes(trackTop, trackPx, ground, dustColor.copy(alpha = 0.5f))
        }
        val x = if (progress != null) run * shown else run / 2
        drawRunningRook(Offset(x, trackTop), rookPx, stride, rookColor, dustColor)
    }
}

/** Small rook hopping on the spot, e.g. next to a bot's name while it thinks. */
@Composable
fun RookThinking(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    val stride by rememberStride()
    val color = MaterialTheme.colorScheme.primary
    Canvas(modifier.size(size).semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate }) {
        val rookPx = this.size.minDimension / (1 + HOP_HEIGHT)
        drawRunningRook(Offset((this.size.width - rookPx) / 2, this.size.height), rookPx, stride, color, dust = null)
    }
}

// ---- Animation clocks ----------------------------------------------------------------------------

@Composable
private fun rememberStride() = rememberInfiniteTransition(label = "rookStride").animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(STRIDE_MS, easing = LinearEasing), RepeatMode.Restart),
    label = "stride",
)

@Composable
private fun rememberGroundScroll() = rememberInfiniteTransition(label = "rookGround").animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(GROUND_MS, easing = LinearEasing), RepeatMode.Restart),
    label = "ground",
)

// ---- Drawing -------------------------------------------------------------------------------------

private fun DrawScope.drawTrack(top: Float, height: Float, color: Color) {
    drawRoundRect(color, Offset(0f, top), Size(size.width, height), CornerRadius(height / 2))
}

/** Dashes sliding left under a rook that runs on the spot. */
private fun DrawScope.drawGroundDashes(top: Float, height: Float, scroll: Float, color: Color) {
    val gap = size.width / DASH_COUNT
    val y = top + height / 2
    clipRect(left = height, top = top, right = size.width - height, bottom = top + height) {
        repeat(DASH_COUNT + 1) { i ->
            val x = (i - scroll) * gap
            drawLine(
                color,
                Offset(x, y),
                Offset(x + gap * DASH_LENGTH, y),
                strokeWidth = height * DASH_THICKNESS,
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * One rook mid-stride (internal so screenshot tests can draw single frames).
 * [stride] runs 0..1 per hop: up, lean forward, land with a squash,
 * and kick up two puffs of dust behind on landing. [feet] is the bottom-left point of the rook at rest.
 */
internal fun DrawScope.drawRunningRook(feet: Offset, rookPx: Float, stride: Float, color: Color, dust: Color?) {
    val hop = abs(sin(stride * PI)).toFloat()
    val landing = 1f - hop // 1 on the ground, 0 at the top of the hop
    val squash = SQUASH * landing * landing
    val lift = hop * HOP_HEIGHT * rookPx
    val pivot = Offset(feet.x + rookPx / 2, feet.y)

    dust?.let { drawDust(Offset(feet.x, feet.y), rookPx, stride, it) }
    // Shadow shrinks as the rook rises.
    val shadowWidth = rookPx * (SHADOW_WIDTH - SHADOW_SHRINK * hop)
    drawOval(
        Color.Black.copy(alpha = SHADOW_ALPHA),
        Offset(pivot.x - shadowWidth / 2, feet.y - rookPx * SHADOW_HEIGHT / 2),
        Size(shadowWidth, rookPx * SHADOW_HEIGHT),
    )

    translate(top = -lift) {
        scale(scaleX = 1f + squash, scaleY = 1f - squash, pivot = pivot) {
            rotate(leanDegrees(stride), pivot = pivot) {
                translate(feet.x, feet.y - rookPx) { drawRook(rookPx, color) }
            }
        }
    }
}

/** Two puffs behind the rook that grow and fade just after each landing. */
private fun DrawScope.drawDust(feet: Offset, rookPx: Float, stride: Float, color: Color) {
    val age = (stride + HALF) % 1f // 0 at landing
    if (age > DUST_LIFETIME) return
    val fade = 1f - age / DUST_LIFETIME
    DUST_PUFFS.forEach { (back, radius) ->
        val r = rookPx * radius * (DUST_START_SCALE + age)
        drawCircle(color.copy(alpha = DUST_ALPHA * fade), r, Offset(feet.x - rookPx * back * (HALF + age), feet.y - r))
    }
}

/** Leans forward on the way up and straightens on landing, between 0 and [LEAN_DEGREES]. */
private fun leanDegrees(stride: Float): Float = LEAN_DEGREES * HALF * (1f + sin(stride * 2 * PI).toFloat())

private const val HALF = 0.5f
private const val DASH_LENGTH = 0.35f
private const val DASH_THICKNESS = 0.35f
private const val SHADOW_WIDTH = 0.75f
private const val SHADOW_SHRINK = 0.3f
private const val SHADOW_HEIGHT = 0.1f
private const val SHADOW_ALPHA = 0.18f

/** Share of a stride (from landing) during which the dust puffs are visible. */
private const val DUST_LIFETIME = 0.6f
private const val DUST_START_SCALE = 0.6f
private const val DUST_ALPHA = 0.35f

/** Each puff: distance behind the rook and radius, as fractions of the rook's size. */
private val DUST_PUFFS = listOf(0.15f to 0.10f, 0.32f to 0.07f)

/** An original rook silhouette in a [size] x [size] box: base, plinth, tapered tower, collar, three merlons. */
private fun DrawScope.drawRook(size: Float, color: Color) {
    val corner = CornerRadius(size * RookShape.CORNER)
    fun block(unit: Rect, blockColor: Color = color) {
        drawRoundRect(blockColor, unit.topLeft * size, unit.size * size, corner)
    }
    val tower = Path().apply {
        RookShape.TOWER.forEachIndexed { i, point ->
            if (i == 0) moveTo(point.x * size, point.y * size) else lineTo(point.x * size, point.y * size)
        }
        close()
    }
    block(RookShape.BASE)
    block(RookShape.PLINTH)
    drawPath(tower, color)
    block(RookShape.COLLAR)
    RookShape.MERLONS.forEach { block(it) }
    // A slit window gives the tower some character.
    block(RookShape.WINDOW, Color.Black.copy(alpha = RookShape.WINDOW_ALPHA))
}

/** Rook silhouette in unit coordinates (0..1 of the rook's box), top-left origin. */
private object RookShape {
    const val CORNER = 0.04f
    const val WINDOW_ALPHA = 0.22f
    val BASE = Rect(0.14f, 0.86f, 0.86f, 1.0f)
    val PLINTH = Rect(0.21f, 0.77f, 0.79f, 0.88f)
    val TOWER = listOf(Offset(0.31f, 0.35f), Offset(0.69f, 0.35f), Offset(0.73f, 0.79f), Offset(0.27f, 0.79f))
    val COLLAR = Rect(0.22f, 0.25f, 0.78f, 0.37f)
    val MERLONS = listOf(
        Rect(0.22f, 0.07f, 0.36f, 0.27f),
        Rect(0.43f, 0.07f, 0.57f, 0.27f),
        Rect(0.64f, 0.07f, 0.78f, 0.27f),
    )
    val WINDOW = Rect(0.46f, 0.47f, 0.54f, 0.63f)
}
