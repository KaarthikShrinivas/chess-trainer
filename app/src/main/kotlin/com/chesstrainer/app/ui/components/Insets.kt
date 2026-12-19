package com.chesstrainer.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp

/** Widest a column of text and cards may grow on tablets and in landscape. */
private val READABLE_WIDTH = 600.dp

/** Root modifier for a tab screen: the bottom menu already handles the bottom inset. */
@Composable
fun Modifier.tabScreen(): Modifier = fillMaxSize()
    .background(MaterialTheme.colorScheme.background)
    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))

/** Root modifier for a full-screen screen with no bottom menu. */
@Composable
fun Modifier.fullScreen(): Modifier = fillMaxSize()
    .background(MaterialTheme.colorScheme.background)
    .safeDrawingPadding()

/** Full width on phones; centred and capped on wide screens so lines stay easy to read. */
fun Modifier.readableWidth(): Modifier = fillMaxWidth()
    .wrapContentWidth(Alignment.CenterHorizontally)
    .widthIn(max = READABLE_WIDTH)

/** Board corners rounded slightly with a soft shadow, so the board reads as a physical object. */
@Composable
fun Modifier.boardFrame(): Modifier = shadow(BOARD_ELEVATION, MaterialTheme.shapes.extraSmall)
    .clip(MaterialTheme.shapes.extraSmall)

private val BOARD_ELEVATION = 6.dp
