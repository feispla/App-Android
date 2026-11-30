package com.vants.app.ui

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vants.app.data.security.BiometricGate
import com.vants.app.domain.AiTaskRecord
import com.vants.app.domain.ApprovalStatus
import com.vants.app.domain.ScoutingReportRecord
import com.vants.app.domain.VantsPhase2Validator
import com.vants.app.ui.screens.ApprovalQueueScreen
import com.vants.app.ui.screens.AuthScreen
import com.vants.app.ui.screens.CommandScreen
import com.vants.app.ui.screens.LeaderboardScreen
import com.vants.app.ui.screens.ProfileScreen
import com.vants.app.ui.screens.ScoutingScreen
import com.vants.app.ui.screens.TournamentScreen
import com.vants.app.ui.theme.VantsColors
import com.vants.app.ui.theme.VantsTheme

/** FragmentActivity es requisito de BiometricPrompt; sigue funcionando con Compose (`setContent`). */
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VantsTheme {
                VantsAndroidApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VantsAndroidApp(
    viewModel: VantsViewModel = viewModel(),
    phase2: Phase2ViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val p2 by phase2.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.user?.uid) { phase2.bind(state.user) }

    LaunchedEffect(state.statusMessage, state.errorMessage) {
        val message = state.errorMessage ?: state.statusMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearMessages()
        }
    }

    LaunchedEffect(p2.statusMessage, p2.errorMessage) {
        val message = p2.errorMessage ?: p2.statusMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            phase2.clearMessages()
        }
    }

    if (state.isAuthLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = VantsColors.Crimson)
        }
        return
    }

    val user = state.user
    if (user == null) {
        Scaffold(
            containerColor = VantsColors.Background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding)) {
                AuthScreen(
                    isBusy = state.isAuthBusy,
                    onGoogleSignIn = { viewModel.signInWithGoogle(context) },
                    onEmailSignIn = viewModel::signInWithEmail,
                    onEmailRegister = viewModel::registerWithEmail,
                )
            }
        }
        return
    }

    // Decisiones HITL críticas (prioridad >= 4) piden biometría / credencial del dispositivo.
    fun guardedDecision(priority: Int, subtitle: String, action: () -> Unit) {
        if (VantsPhase2Validator.requiresBiometric(priority) && activity != null) {
            BiometricGate.authenticate(
                activity = activity,
                title = "Confirma tu identidad",
                subtitle = subtitle,
                onSuccess = action,
                onFailure = { /* cancelado: no se escribe nada en Firestore */ },
            )
        } else {
            action()
        }
    }

    val approvedTasks = state.tasks.count { it.status == ApprovalStatus.APPROVED }
    val approvedScouting = state.scoutingReports.count { it.status == ApprovalStatus.APPROVED }
    val processedEvents = p2.events.count { it.status.wireValue == "processed" }
    val myScore = VantsPhase2Validator.computeOperatorScore(approvedTasks, approvedScouting, processedEvents)

    Scaffold(
        containerColor = VantsColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = VantsColors.Surface,
                    titleContentColor = VantsColors.TextPrimary,
                ),
                title = {
                    Column {
                        Text(
                            text = "NÚCLEO VANTS",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Android · ${state.organizationId}",
                            style = MaterialTheme.typography.labelMedium,
                            color = VantsColors.CrimsonBright,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.selectTab(VantsTab.PROFILE) }) {
                        Icon(
                            imageVector = Icons.Default.Android,
                            contentDescription = "Perfil Android",
                            tint = if (state.selectedTab == VantsTab.PROFILE) VantsColors.CrimsonBright else VantsColors.TextSecondary,
                        )
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar(containerColor = VantsColors.Surface) {
                VantsTab.entries.filter { it != VantsTab.PROFILE }.forEach { tab ->
                    val icon = when (tab) {
                        VantsTab.COMMAND -> Icons.Default.Terminal
                        VantsTab.APPROVALS -> Icons.Default.AssignmentTurnedIn
                        VantsTab.SCOUTING -> Icons.Default.Radar
                        VantsTab.TOURNAMENTS -> Icons.Default.SportsEsports
                        VantsTab.LEADERBOARD -> Icons.Default.EmojiEvents
                        VantsTab.PROFILE -> Icons.Default.Android
                    }
                    val badgeCount = when (tab) {
                        VantsTab.APPROVALS -> state.pendingTasksCount
                        VantsTab.SCOUTING -> state.pendingScoutingCount
                        else -> 0
                    }

                    NavigationBarItem(
                        selected = state.selectedTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        label = { Text(tab.labelEs, maxLines = 1) },
                        icon = {
                            if (badgeCount > 0) {
                                BadgedBox(badge = { Badge { Text(badgeCount.toString()) } }) {
                                    Icon(imageVector = icon, contentDescription = tab.labelEs)
                                }
                            } else {
                                Icon(imageVector = icon, contentDescription = tab.labelEs)
                            }
                        },
                    )
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (!user.emailVerified) {
                EmailVerificationBanner(
                    onResend = viewModel::resendVerificationEmail,
                    onReload = viewModel::reloadVerificationStatus,
                )
            }

            when (state.selectedTab) {
                VantsTab.COMMAND -> CommandScreen(
                    state = state,
                    onRoleSelected = viewModel::selectRole,
                    onDomainSelected = viewModel::selectDomainOverride,
                    onPromptChange = viewModel::updatePrompt,
                    onDispatch = viewModel::dispatchPrompt,
                    onOpenApprovals = { viewModel.selectTab(VantsTab.APPROVALS) },
                )

                VantsTab.APPROVALS -> ApprovalQueueScreen(
                    state = state,
                    onDecideTask = { task: AiTaskRecord, decision: ApprovalStatus ->
                        guardedDecision(task.priority, "Decisión HITL de prioridad ${task.priority}") {
                            viewModel.decideTask(task, decision)
                        }
                    },
                )

                VantsTab.SCOUTING -> ScoutingScreen(
                    state = state,
                    onDecideReport = { report: ScoutingReportRecord, decision: ApprovalStatus ->
                        // Los reportes de scouting se vinculan a tareas de prioridad alta: siempre se confirma.
                        guardedDecision(VantsPhase2Validator.BIOMETRIC_PRIORITY_THRESHOLD, "Scouting de ${report.playerTag}") {
                            viewModel.decideScoutingReport(report, decision)
                        }
                    },
                )

                VantsTab.TOURNAMENTS -> TournamentScreen(
                    state = p2,
                    emailVerified = user.emailVerified,
                    onIngest = { draft -> phase2.ingestEvent(user, state.organizationId, state.selectedRole, draft) },
                    onMarkProcessed = { event -> phase2.markProcessed(user, event) },
                )

                VantsTab.LEADERBOARD -> LeaderboardScreen(
                    state = p2,
                    myUid = user.uid,
                    myScore = myScore,
                    emailVerified = user.emailVerified,
                    onPublish = { phase2.publishScore(user, myScore) },
                )

                VantsTab.PROFILE -> ProfileScreen(
                    state = state,
                    onOrganizationIdChange = viewModel::updateOrganizationId,
                    onResendVerification = viewModel::resendVerificationEmail,
                    onReloadVerification = viewModel::reloadVerificationStatus,
                    onSignOut = { viewModel.signOut(context) },
                )
            }
        }
    }
}

@Composable
private fun EmailVerificationBanner(
    onResend: () -> Unit,
    onReload: () -> Unit,
) {
    Surface(
        color = VantsColors.AmberContainer,
        border = BorderStroke(1.dp, VantsColors.Amber),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "Verifica tu correo para habilitar escrituras HITL en Firestore",
                style = MaterialTheme.typography.labelMedium,
                color = VantsColors.Amber,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onResend) {
                    Text("Reenviar", color = VantsColors.TextPrimary)
                }
                TextButton(onClick = onReload) {
                    Text("Ya verifiqué", color = VantsColors.Emerald, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
