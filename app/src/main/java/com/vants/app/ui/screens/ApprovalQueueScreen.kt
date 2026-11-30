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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import com.vants.app.domain.AiTaskRecord
import com.vants.app.domain.ApprovalStatus
import com.vants.app.ui.VantsUiState
import com.vants.app.ui.theme.VantsColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class QueueFilter(val label: String) {
    ALL("Todas"),
    PENDING("Pendientes"),
    APPROVED("Aprobadas"),
    REJECTED("Rechazadas"),
}

@Composable
fun ApprovalQueueScreen(
    state: VantsUiState,
    onDecideTask: (AiTaskRecord, ApprovalStatus) -> Unit,
) {
    var filter by rememberSaveable { mutableStateOf(QueueFilter.ALL) }

    val filteredTasks = when (filter) {
        QueueFilter.ALL -> state.tasks
        QueueFilter.PENDING -> state.tasks.filter { it.status == ApprovalStatus.PENDING_APPROVAL }
        QueueFilter.APPROVED -> state.tasks.filter { it.status == ApprovalStatus.APPROVED }
        QueueFilter.REJECTED -> state.tasks.filter { it.status == ApprovalStatus.REJECTED }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QueueFilter.entries.forEach { option ->
                FilterChip(
                    selected = filter == option,
                    onClick = { filter = option },
                    label = { Text(option.label) },
                )
            }
        }

        if (filteredTasks.isEmpty()) {
            Surface(
                color = VantsColors.Surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, VantsColors.SurfaceBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Sin tareas en esta vista",
                        style = MaterialTheme.typography.titleMedium,
                        color = VantsColors.TextPrimary,
                    )
                    Text(
                        text = "Envía una orden desde la pestaña Consola para verla aquí en tiempo real desde Firestore.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VantsColors.TextSecondary,
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(filteredTasks, key = { it.id }) { task ->
                    HitlTaskCard(
                        task = task,
                        isBusy = task.id in state.pendingDecisionIds,
                        emailVerified = state.user?.emailVerified == true,
                        onApprove = { onDecideTask(task, ApprovalStatus.APPROVED) },
                        onReject = { onDecideTask(task, ApprovalStatus.REJECTED) },
                    )
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun HitlTaskCard(
    task: AiTaskRecord,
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
                Text(
                    text = "${task.targetAgent.agentName} · P${task.priority}",
                    style = MaterialTheme.typography.titleMedium,
                    color = VantsColors.TextPrimary,
                )
                StatusPill(status = task.status)
            }

            Text(
                text = task.prompt,
                style = MaterialTheme.typography.bodyMedium,
                color = VantsColors.TextPrimary,
                fontWeight = FontWeight.Medium,
            )

            Surface(
                color = VantsColors.SurfaceElevated,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Herramienta: ${task.toolName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = VantsColors.CrimsonBright,
                    )
                    Text(
                        text = task.toolSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = VantsColors.TextSecondary,
                    )
                }
            }

            Text(
                text = task.responseText,
                style = MaterialTheme.typography.bodyMedium,
                color = VantsColors.TextSecondary,
            )

            HorizontalDivider(color = VantsColors.SurfaceBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${task.userRole.labelEs} · ${formatShortTime(task.createdAtMillis)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = VantsColors.TextSecondary,
                )
                Text(
                    text = task.engineMode,
                    style = MaterialTheme.typography.labelMedium,
                    color = VantsColors.TextSecondary,
                )
            }

            if (task.status == ApprovalStatus.PENDING_APPROVAL) {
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
                        Text("Rechazar", color = VantsColors.CrimsonBright)
                    }

                    Button(
                        onClick = onApprove,
                        enabled = !isBusy && emailVerified,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VantsColors.Emerald),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Color.White,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color(0xFF022C22),
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = "Aprobar",
                                color = Color(0xFF022C22),
                                fontWeight = FontWeight.Bold,
                            )
                        }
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
                        text = "Estado terminal HITL sellado por firestore.rules",
                        style = MaterialTheme.typography.labelMedium,
                        color = VantsColors.TextSecondary,
                    )
                }
            }
        }
    }
}

@Composable
fun StatusPill(status: ApprovalStatus) {
    val (bg, fg) = when (status) {
        ApprovalStatus.PENDING_APPROVAL -> VantsColors.AmberContainer to VantsColors.Amber
        ApprovalStatus.APPROVED -> VantsColors.EmeraldContainer to VantsColors.Emerald
        ApprovalStatus.REJECTED -> VantsColors.CrimsonMuted to VantsColors.CrimsonBright
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp),
    ) {
        Text(
            text = status.labelEs,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

private fun formatShortTime(millis: Long): String {
    val formatter = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
    return formatter.format(Date(millis))
}
