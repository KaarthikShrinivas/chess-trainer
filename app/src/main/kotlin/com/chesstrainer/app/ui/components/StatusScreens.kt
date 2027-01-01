package com.chesstrainer.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.chesstrainer.app.ui.theme.Spacing

private val LOADER_MAX_WIDTH = 420.dp

/**
 * Shown while the engine works. With [onLeave] the work carries on in the background, and a button
 * offers to come back later. Scrolls, so it fits any screen and text size.
 */
@Composable
fun WaitingScreen(text: String, progress: Float?, note: String? = null, onLeave: (() -> Unit)? = null) {
    CenteredColumn {
        CoachText(text)
        RookLoader(progress, Modifier.widthIn(max = LOADER_MAX_WIDTH))
        note?.let { MutedText(it) }
        onLeave?.let { SecondaryButton("Come back later", it) }
    }
}

/** One message and the one thing to do about it. */
@Composable
fun MessageScreen(text: String, actionLabel: String, onAction: () -> Unit) {
    CenteredColumn {
        CoachText(text)
        PrimaryButton(actionLabel, onAction)
    }
}

/** Centred in the free space, aligned left like the rest of the app. */
@Composable
fun CenteredColumn(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).readableWidth().padding(Spacing.edge),
            verticalArrangement = Arrangement.spacedBy(Spacing.l),
            content = content,
        )
    }
}
