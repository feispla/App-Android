package com.vants.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vants.app.ui.Phase2UiState
import com.vants.app.ui.theme.VantsColors

@Composable
fun LeaderboardScreen(
    state: Phase2UiState,
    myUid: String,
    myScore: Long,
    emailVerified: Boolean,
    onPublish: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = VantsColors.Surface),
                border = BorderStroke(1.dp, VantsColors.SurfaceBorder),
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tu puntaje de operador", style = MaterialTheme.typography.labelMedium, color = VantsColors.TextSecondary)
                    Text("$myScore pts", style = MaterialTheme.typography.headlineSmall, color = VantsColors.Emerald)
                    Text(
                        "100 por tarea aprobada · 50 por scouting aprobado · 25 por evento procesado. " +
                            "Publicarlo es opcional y queda visible para todos los operadores.",
                        style = MaterialTheme.typography.labelMedium,
                        color = VantsColors.TextSecondary,
                    )
                    Button(
                        onClick = onPublish,
                        enabled = emailVerified && !state.isPublishing,
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VantsColors.Crimson),
                    ) {
                        Text("Publicar en ranking público", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        if (state.leaderboard.isEmpty()) {
            item {
                Text(
                    "Nadie ha publicado puntaje todavía. Sé el primero.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VantsColors.TextSecondary,
                )
            }
        }

        itemsIndexed(state.leaderboard, key = { _, entry -> entry.uid }) { index, entry ->
            val isMe = entry.uid == myUid
            Card(
                colors = CardDefaults.cardColors(containerColor = if (isMe) VantsColors.CrimsonMuted else VantsColors.Surface),
                border = BorderStroke(1.dp, if (isMe) VantsColors.Crimson else VantsColors.SurfaceBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "#${index + 1}  ${entry.displayName}${if (isMe) " (tú)" else ""}",
                        style = MaterialTheme.typography.titleMedium,
                        color = VantsColors.TextPrimary,
                    )
                    Text("${entry.score} pts", style = MaterialTheme.typography.titleMedium, color = VantsColors.Emerald)
                }
            }
        }
    }
}
