package com.chesstrainer.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp

private val SQUARE = 10.dp
private val GAP = 6.dp

/** One small square per step, filled up to the [current] one (0-based). */
@Composable
fun StepSquares(current: Int, total: Int) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.clearAndSetSemantics { contentDescription = "Step ${current + 1} of $total" },
        horizontalArrangement = Arrangement.spacedBy(GAP),
    ) {
        repeat(total) { index ->
            Box(Modifier.size(SQUARE).background(if (index <= current) colors.primary else colors.outlineVariant))
        }
    }
}
