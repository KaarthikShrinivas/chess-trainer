package com.chesstrainer.app.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chesstrainer.app.ui.components.AppCard
import com.chesstrainer.app.ui.components.InitialAvatar
import com.chesstrainer.app.ui.components.MenuRow
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.SectionTitle
import com.chesstrainer.app.ui.components.fullScreen
import com.chesstrainer.app.ui.theme.AppColors

/** Profile: header, linked account, ratings per category, play style, recent games. */
@Composable
fun ProfileScreen(onBack: () -> Unit, profile: UserProfile = LocalProfile.current) {
    Column(Modifier.fullScreen().verticalScroll(rememberScrollState())) {
        ScreenTopBar("Profile", onBack = onBack)
        ProfileHeader(profile)
        SectionTitle("STATS")
        RatingsGrid(profile)
        SectionTitle("PLAY STYLE")
        AppCard {
            val remaining = (UserProfile.GAMES_FOR_STYLE_PROFILE - profile.gamesCount).coerceAtLeast(0)
            MenuRow(
                Icons.Filled.Star,
                "Personality and style",
                "Play or import $remaining more games to unlock",
                enabled = false,
            )
        }
        SectionTitle("RECENT GAMES")
        AppCard {
            Text(
                "No games yet. Games you play or import will appear here.",
                color = AppColors.TextSecondary,
                modifier = Modifier.padding(16.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun ProfileHeader(profile: UserProfile) {
    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        InitialAvatar(profile.displayName, size = 72.dp)
        Column(Modifier.padding(start = 16.dp)) {
            Text(profile.displayName, color = AppColors.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(
                profile.chessComUsername?.let { "chess.com: $it" } ?: "No chess.com account linked",
                color = AppColors.TextSecondary,
                fontSize = 13.sp,
            )
            OutlinedButton(onClick = {}, enabled = false, modifier = Modifier.padding(top = 8.dp)) {
                Text("Link chess.com (coming soon)")
            }
        }
    }
}

@Composable
private fun RatingsGrid(profile: UserProfile) {
    Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RatingCategory.entries.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { category ->
                    RatingTile(category.label, profile.ratings[category], Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun RatingTile(label: String, rating: Int?, modifier: Modifier) {
    Column(
        modifier = modifier
            .background(AppColors.Surface, RoundedCornerShape(12.dp))
            .padding(14.dp),
    ) {
        Text(label, color = AppColors.TextSecondary, fontSize = 13.sp)
        Text(
            rating?.toString() ?: "--",
            color = AppColors.TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
