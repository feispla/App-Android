package com.vants.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vants.app.domain.AgentDomain
import com.vants.app.domain.VantsUserRole
import com.vants.app.ui.VantsUiState
import com.vants.app.ui.theme.VantsColors

private data class MobilePromptPreset(
    val title: String,
    val prompt: String,
    val domain: AgentDomain,
)

private val MOBILE_PRESETS = listOf(
    MobilePromptPreset(
        title = "Scouting MLBB",
        prompt = "Evalúa al jugador Kairox#LATAM de Mobile Legends región LATAM para rol jungla y genera un reporte de scouting HITL.",
        domain = AgentDomain.SCOUTING,
    ),
    MobilePromptPreset(
        title = "Táctica Free Fire",
        prompt = "Diseña un plan de rotaciones seguras y zonas tempranas para Free Fire competitivo LATAM en torneo móvil.",
        domain = AgentDomain.TACTICS,
    ),
    MobilePromptPreset(
        title = "Patrocinio EMV",
        prompt = "Calcula el ROI y EMV estimado para una marca de accesorios móviles con 240 segundos de exposición y 15000 espectadores.",
        domain = AgentDomain.SPONSORSHIP,
    ),
    MobilePromptPreset(
        title = "Alerta Comunidad",
        prompt = "Redacta un anuncio de convocatoria para torneo abierto de COD Mobile este viernes, retenido para aprobación HITL.",
        domain = AgentDomain.COMMUNITY,
    ),
)

@Composable
fun CommandScreen(
    state: VantsUiState,
    onRoleSelected: (VantsUserRole) -> Unit,
    onDomainSelected: (AgentDomain?) -> Unit,
    onPromptChange: (String) -> Unit,
    onDispatch: () -> Unit,
    onOpenApprovals: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Resumen rápido de KPIs móviles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            KpiMiniCard(
                modifier = Modifier.weight(1f),
                label = "Pendientes HITL",
                value = state.pendingTasksCount.toString(),
                accent = VantsColors.Amber,
            )
            KpiMiniCard(
                modifier = Modifier.weight(1f),
                label = "Reportes Scout",
                value = state.scoutingReports.size.toString(),
                accent = VantsColors.Emerald,
            )
            KpiMiniCard(
                modifier = Modifier.weight(1f),
                label = "Total Órdenes",
                value = state.tasks.size.toString(),
                accent = VantsColors.CrimsonBright,
            )
        }

        // Selector de rol operativo
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Rol operativo",
                style = MaterialTheme.typography.labelMedium,
                color = VantsColors.TextSecondary,
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                VantsUserRole.entries.forEach { role ->
                    FilterChip(
                        selected = state.selectedRole == role,
                        onClick = { onRoleSelected(role) },
                        label = { Text(role.labelEs) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VantsColors.CrimsonMuted,
                            selectedLabelColor = Color(0xFFFECACA),
                        ),
                    )
                }
            }
        }

        // Selector de agente (Auto o específico)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Agente destino (6 agentes Android)",
                style = MaterialTheme.typography.labelMedium,
                color = VantsColors.TextSecondary,
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = state.selectedDomainOverride == null,
                    onClick = { onDomainSelected(null) },
                    label = { Text("Auto") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VantsColors.Crimson,
                        selectedLabelColor = Color.White,
                    ),
                )
                AgentDomain.entries.forEach { domain ->
                    FilterChip(
                        selected = state.selectedDomainOverride == domain,
                        onClick = { onDomainSelected(domain) },
                        label = { Text(domain.labelEs) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VantsColors.Crimson,
                            selectedLabelColor = Color.White,
                        ),
                    )
                }
            }
        }

        // Plantillas rápidas de esports móviles
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = VantsColors.Amber,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Órdenes rápidas (Esports Móvil)",
                    style = MaterialTheme.typography.labelMedium,
                    color = VantsColors.TextSecondary,
                )
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MOBILE_PRESETS.forEach { preset ->
                    SuggestionChip(
                        onClick = {
                            onDomainSelected(preset.domain)
                            onPromptChange(preset.prompt)
                        },
                        label = { Text(preset.title) },
                    )
                }
            }
        }

        // Consola de envío
        Card(
            colors = CardDefaults.cardColors(containerColor = VantsColors.Surface),
            border = BorderStroke(1.dp, VantsColors.SurfaceBorder),
            shape = RoundedCornerShape(16.dp),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = VantsColors.CrimsonBright,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Nueva orden para Núcleo VANTS",
                        style = MaterialTheme.typography.titleMedium,
                        color = VantsColors.TextPrimary,
                    )
                }

                OutlinedTextField(
                    value = state.promptText,
                    onValueChange = onPromptChange,
                    placeholder = {
                        Text("Ej. Evalúa a Nova#LATAM en Mobile Legends y prepara reporte de scouting...")
                    },
                    minLines = 4,
                    maxLines = 7,
                    modifier = Modifier.fillMaxWidth(),
                )

                val emailVerified = state.user?.emailVerified == true
                Button(
                    onClick = onDispatch,
                    enabled = !state.isDispatching && state.promptText.isNotBlank() && emailVerified,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VantsColors.Crimson),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                ) {
                    if (state.isDispatching) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.size(10.dp))
                        Text("Orquestando con Firebase AI Logic...")
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = "Ejecutar y enviar a cola HITL",
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Text(
                    text = "Modo Android: toda tarea se crea en pending_approval (engineMode = firebase_ai_logic). Ninguna acción se ejecuta sin tu aprobación humana.",
                    style = MaterialTheme.typography.labelMedium,
                    color = VantsColors.TextSecondary,
                )
            }
        }

        // Vista previa de la última tarea creada
        state.tasks.firstOrNull()?.let { latest ->
            Surface(
                onClick = onOpenApprovals,
                color = VantsColors.SurfaceElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, VantsColors.SurfaceBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Última orden · ${latest.targetAgent.agentName} · ${latest.status.labelEs}",
                        style = MaterialTheme.typography.labelMedium,
                        color = VantsColors.CrimsonBright,
                    )
                    Text(
                        text = latest.prompt,
                        style = MaterialTheme.typography.bodyMedium,
                        color = VantsColors.TextPrimary,
                        maxLines = 2,
                    )
                    Text(
                        text = "Toca para revisar y aprobar en Cola HITL →",
                        style = MaterialTheme.typography.labelMedium,
                        color = VantsColors.TextSecondary,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun KpiMiniCard(
    modifier: Modifier,
    label: String,
    value: String,
    accent: Color,
) {
    Surface(
        modifier = modifier,
        color = VantsColors.Surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, VantsColors.SurfaceBorder),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = accent,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = VantsColors.TextSecondary,
                maxLines = 1,
            )
        }
    }
}
