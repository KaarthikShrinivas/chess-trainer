package com.chesstrainer.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.chesstrainer.app.ui.theme.AppColors

/** Root modifier for a tab screen: the bottom menu already handles the bottom inset. */
@Composable
fun Modifier.tabScreen(): Modifier = fillMaxSize()
    .background(AppColors.Background)
    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))

/** Root modifier for a full-screen screen with no bottom menu. */
@Composable
fun Modifier.fullScreen(): Modifier = fillMaxSize()
    .background(AppColors.Background)
    .safeDrawingPadding()
