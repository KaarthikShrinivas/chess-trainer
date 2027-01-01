package com.chesstrainer.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/** Share of a wide screen's width for the picture. */
private const val PICTURE_SHARE = 0.44f

/**
 * A tab that opens with a large board picture. Upright: [title], picture and content in one
 * scrolling column. Sideways: the picture stays on the left and the rest scrolls beside it.
 */
@Composable
fun HeroLayout(
    picture: @Composable () -> Unit,
    title: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(Modifier.tabScreen()) {
        if (maxWidth > maxHeight) {
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth(PICTURE_SHARE).fillMaxHeight(), Alignment.Center) { picture() }
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                    title()
                    content()
                }
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Column(Modifier.readableWidth()) {
                    title()
                    picture()
                    content()
                }
            }
        }
    }
}
