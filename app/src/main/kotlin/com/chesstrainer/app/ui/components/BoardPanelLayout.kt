package com.chesstrainer.app.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.chesstrainer.app.ui.theme.Spacing

/**
 * A board with a panel about it, shared by review, coach and lessons. Upright: the board from edge
 * to edge, the panel below, both scrolling. Sideways: the board on the left, the panel beside it.
 * [actions] stay in reach at the bottom either way.
 *
 * @param boardChrome height drawn directly under the board inside [board], such as an evaluation bar.
 */
@Composable
fun BoardPanelLayout(
    board: @Composable (size: Dp) -> Unit,
    panel: @Composable ColumnScope.() -> Unit,
    actions: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    boardChrome: Dp = 0.dp,
    scroll: ScrollState = rememberScrollState(),
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val size = panelBoardSize(maxWidth, maxHeight, boardChrome)
        if (maxWidth > maxHeight) {
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) { board(size) }
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    Column(Modifier.weight(1f).verticalScroll(scroll), content = panel)
                    PinnedActions(actions)
                }
            }
        } else {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    board(size)
                    Column(Modifier.readableWidth(), content = panel)
                }
                PinnedActions(actions)
            }
        }
    }
}

@Composable
private fun PinnedActions(actions: (@Composable () -> Unit)?) {
    if (actions == null) return
    Column(Modifier.fillMaxWidth()) {
        Hairline()
        Box(Modifier.readableWidth().padding(horizontal = Spacing.edge, vertical = Spacing.m)) { actions() }
    }
}
