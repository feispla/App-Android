package com.vants.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vants.app.domain.ApprovalStatus
import com.vants.app.domain.ScoutingReportRecord
import com.vants.app.ui.VantsUiState
import com.vants.app.ui.theme.VantsColors

@Composable
fun ScoutingScreen(
    state: VantsUiState,
    onDecideReport: (ScoutingReportRecord, ApprovalStatus) -> Unit,
) {
    if (state.scoutingReports.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
        ) {
            Surface(
                color = VantsColors.Surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, VantsColors.SurfaceBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Sin reportes de ScoutAgent todavía",
                        style = MaterialTheme.typography.titleMedium,
                        color = VantsColors.TextPrimary,
                    )
                    Text(
                        text = "Usa el preset 'Scouting MLBB' o pide evaluar un jugador desde Consola. El reporte se vinculará atómicamente con su tarea HITL.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VantsColors.TextSecondary,
                    )
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(state.scoutingReports, key = { it.id }) { report ->
            ScoutingReportCard(
                report = report,
                isBusy = report.id in state.pendingDecisionIds,
                emailVerified = state.user?.emailVerified == true,
                onApprove = { onDecideReport(report, ApprovalStatus.APPROVED) },
                onReject = { onDecideReport(report, ApprovalStatus.REJECTED) },
            )
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun ScoutingReportCard(
    report: ScoutingReportRecord,
    isBusy: Boolean,
    emailVerified: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = VantsColors.Surface),
        border = BorderStroke(1.dp, VantsColors.SurfaceBorder),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = report.playerTag,
                        style = MaterialTheme.typography.titleLarge,
                        color = VantsColors.TextPrimary,
                    )
                    Text(
                        text = "${report.gameTitle} · ${report.region}",
                        style = MaterialTheme.typography.labelMedium,
                        color = VantsColors.TextSecondary,
                    )
                }
                StatusPill(status = report.status)
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Rendimiento compuesto",
                        style = MaterialTheme.typography.labelMedium,
                        color = VantsColors.TextSecondary,
                    )
                    Text(
                        text = "${report.performanceScore.toInt()} / 100",
                        style = MaterialTheme.typography.labelMedium,
                        color = VantsColors.Emerald,
                        fontWeight = FontWeight.Bold,
                    )
                }
                LinearProgressIndicator(
                    progress = { (report.performanceScore / 100.0).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = VantsColors.Emerald,
                    trackColor = VantsColors.SurfaceElevated,
                )
            }

            if (report.strengths.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Fortalezas",
                        style = MaterialTheme.typography.labelMedium,
                        color = VantsColors.Emerald,
                    )
                    report.strengths.forEach { item ->
                        Text(
                            text = "• $item",
                            style = MaterialTheme.typography.bodyMedium,
                            color = VantsColors.TextPrimary,
                        )
                    }
                }
            }

            if (report.riskFactors.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Factores de riesgo",
                        style = MaterialTheme.typography.labelMedium,
                        color = VantsColors.Amber,
                    )
                    report.riskFactors.forEach { item ->
                        Text(
                            text = "• $item",
                            style = MaterialTheme.typography.bodyMedium,
                            color = VantsColors.TextSecondary,
                        )
                    }
                }
            }

            Surface(
                color = VantsColors.SurfaceElevated,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Recomendación: ${report.recommendation}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VantsColors.TextPrimary,
                    modifier = Modifier.padding(10.dp),
                )
            }

            if (report.status == ApprovalStatus.PENDING_APPROVAL) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onReject,
                        enabled = !isBusy && emailVerified,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, VantsColors.Crimson),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = null,
                            tint = VantsColors.CrimsonBright,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Descartar", color = VantsColors.CrimsonBright)
                    }

                    Button(
                        onClick = onApprove,
                        enabled = !isBusy && emailVerified,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VantsColors.Emerald),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color(0xFF022C22),
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = "Aprobar fichaje",
                            color = Color(0xFF022C22),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = VantsColors.TextSecondary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "Reporte sellado (tarea vinculada: ${report.taskId})",
                        style = MaterialTheme.typography.labelMedium,
                        color = VantsColors.TextSecondary,
                    )
                }
            }
        }
    }
}
