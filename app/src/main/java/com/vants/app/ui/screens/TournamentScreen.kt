package com.vants.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vants.app.domain.MatchEventDraft
import com.vants.app.domain.MatchEventRecord
import com.vants.app.domain.MatchEventStatus
import com.vants.app.domain.MatchProvider
import com.vants.app.ui.Phase2UiState
import com.vants.app.ui.theme.VantsColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TournamentScreen(
    state: Phase2UiState,
    emailVerified: Boolean,
    onIngest: (MatchEventDraft) -> Unit,
    onMarkProcessed: (MatchEventRecord) -> Unit,
) {
    var provider by rememberSaveable { mutableStateOf(MatchProvider.FACEIT) }
    var game by rememberSaveable { mutableStateOf("Mobile Legends") }
    var tournament by rememberSaveable { mutableStateOf("") }
    var region by rememberSaveable { mutableStateOf("LATAM") }
    var mvp by rememberSaveable { mutableStateOf("") }
    var score by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = VantsColors.Surface),
            border = BorderStroke(1.dp, VantsColors.SurfaceBorder),
            shape = RoundedCornerShape(16.dp),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Registrar evento de torneo", style = MaterialTheme.typography.titleMedium, color = VantsColors.TextPrimary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MatchProvider.entries.forEach { option ->
                        FilterChip(
                            selected = provider == option,
                            onClick = { provider = option },
                            label = { Text(option.labelEs) },
                        )
                    }
                }
                OutlinedTextField(game, { game = it.take(64) }, label = { Text("Juego") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(tournament, { tournament = it.take(100) }, label = { Text("Torneo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(region, { region = it.take(32) }, label = { Text("Región") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(score, { score = it.take(32) }, label = { Text("Marcador") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(mvp, { mvp = it.take(64) }, label = { Text("MVP (Tag#REGIÓN)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Button(
                    onClick = {
                        onIngest(MatchEventDraft(provider, game, tournament, region, mvp, score))
                        tournament = ""
                        mvp = ""
                        score = ""
                    },
                    enabled = emailVerified && !state.isIngesting && tournament.isNotBlank() && mvp.isNotBlank() && score.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VantsColors.Crimson),
                ) {
                    if (state.isIngesting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text("Ingerir evento + tarea HITL", fontWeight = FontWeight.SemiBold)
                    }
                }
                Text(
                    "Cada evento se crea junto a una tarea de IntelAgent en pending_approval (escritura atómica).",
                    style = MaterialTheme.typography.labelMedium,
                    color = VantsColors.TextSecondary,
                )
            }
        }

        Text("Eventos recientes (${state.events.size})", style = MaterialTheme.typography.titleMedium, color = VantsColors.TextPrimary)

        if (state.events.isEmpty()) {
            Text("Aún no hay eventos. Registra el primer resultado de torneo.", style = MaterialTheme.typography.bodyMedium, color = VantsColors.TextSecondary)
        }

        state.events.forEach { event ->
            Card(
                colors = CardDefaults.cardColors(containerColor = VantsColors.Surface),
                border = BorderStroke(1.dp, VantsColors.SurfaceBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(event.tournament, style = MaterialTheme.typography.titleMedium, color = VantsColors.TextPrimary)
                        Text(
                            event.status.labelEs,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (event.status == MatchEventStatus.PROCESSED) VantsColors.Emerald else VantsColors.Amber,
                        )
                    }
                    Text(
                        "${event.provider.labelEs} · ${event.gameTitle} · ${event.region} · ${event.score}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VantsColors.TextSecondary,
                    )
                    Text("MVP: ${event.mvpTag}", style = MaterialTheme.typography.bodyMedium, color = VantsColors.TextPrimary)
                    Text(
                        "Tarea vinculada: ${event.linkedTaskId} · ${SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(event.createdAtMillis))}",
                        style = MaterialTheme.typography.labelMedium,
                        color = VantsColors.TextSecondary,
                    )
                    if (event.status == MatchEventStatus.INGESTED) {
                        OutlinedButton(
                            onClick = { onMarkProcessed(event) },
                            enabled = emailVerified && event.id !in state.processingEventIds,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, VantsColors.Emerald),
                        ) {
                            Text("Marcar procesado", color = VantsColors.Emerald)
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}
