package com.chesstrainer.app.sound

import androidx.compose.runtime.staticCompositionLocalOf

/** Sound player for game screens. Silent unless MainActivity provides the real one. */
val LocalSoundPlayer = staticCompositionLocalOf { NoSoundPlayer }
