package com.chesstrainer.app.feature.learn

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.School
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.chesstrainer.app.ui.components.AppCard
import com.chesstrainer.app.ui.components.MenuRow
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.SectionTitle
import com.chesstrainer.app.ui.components.readableWidth
import com.chesstrainer.app.ui.components.tabScreen

/** Lessons by level. Content arrives in the lessons phase. */
@Composable
fun LearnScreen() {
    Column(Modifier.tabScreen().verticalScroll(rememberScrollState())) {
        ScreenTopBar("Learn")
        Column(Modifier.readableWidth()) {
            SectionTitle("Strategy lessons")
            AppCard {
                MenuRow(Icons.Filled.School, "Beginner", "Under 1000: piece safety, basic checkmates", enabled = false)
                MenuRow(Icons.AutoMirrored.Filled.TrendingUp, "Intermediate", "1000 to 1600: tactics, plans, endgames", enabled = false)
                MenuRow(Icons.Filled.EmojiEvents, "Advanced", "Over 1600: strategy, calculation", enabled = false)
            }
        }
    }
}
