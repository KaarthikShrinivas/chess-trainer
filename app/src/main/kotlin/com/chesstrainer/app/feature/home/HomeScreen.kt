package com.chesstrainer.app.feature.home

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chesstrainer.app.feature.profile.LocalProfile
import com.chesstrainer.app.ui.components.AppCard
import com.chesstrainer.app.ui.components.InitialAvatar
import com.chesstrainer.app.ui.components.MenuRow
import com.chesstrainer.app.ui.components.SectionTitle
import com.chesstrainer.app.ui.components.tabScreen
import com.chesstrainer.app.ui.theme.AppColors

/** Home: profile header, the main play button, and shortcuts to training features. */
@Composable
fun HomeScreen(
    onOpenProfile: () -> Unit,
    onOpenBots: () -> Unit,
    onOpenBoard: () -> Unit,
    onOpenGames: () -> Unit,
    onOpenImport: () -> Unit,
) {
    val profile = LocalProfile.current
    Column(Modifier.tabScreen().verticalScroll(rememberScrollState())) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenProfile)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            InitialAvatar(profile.displayName, size = 44.dp)
            Column(Modifier.padding(start = 12.dp)) {
                Text(profile.displayName, color = AppColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("View profile", color = AppColors.TextSecondary, fontSize = 13.sp)
            }
        }

        Button(
            onClick = onOpenBots,
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Accent, contentColor = AppColors.OnAccent),
        ) {
            Text("Play vs bot", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }

        SectionTitle("TRAIN")
        AppCard {
            MenuRow(Icons.Filled.Edit, "Analysis board", "Move both sides freely", onClick = onOpenBoard)
            MenuRow(Icons.Filled.Search, "Game review", "Find your mistakes and best moves", onClick = onOpenGames)
            MenuRow(Icons.Filled.Add, "Import games", "PGN file or chess.com username", onClick = onOpenImport)
        }

        SectionTitle("YOUR PLAY STYLE")
        AppCard {
            MenuRow(
                Icons.Filled.Star,
                "Play style profile",
                "Unlocks after 20 played or imported games",
                enabled = false,
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}
