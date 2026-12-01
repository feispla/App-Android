package com.vants.app.ui

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.vants.app.ui.screens.VantsClubesScreen
import com.vants.app.ui.screens.VantsEsportsTopHeader
import com.vants.app.ui.screens.VantsInicioScreen
import com.vants.app.ui.screens.VantsJugarScreen
import com.vants.app.ui.screens.VantsMonitorearScreen
import com.vants.app.ui.screens.VantsOrange
import com.vants.app.ui.screens.BarraCompeticion
import com.vants.app.ui.screens.PestanaCompeticion
import com.vants.app.ui.screens.RankingScreen
import com.vants.app.ui.screens.TorneoDetalleScreen
import com.vants.app.ui.screens.TorneosScreen
import com.vants.app.ui.theme.VantsColors
import com.vants.app.ui.theme.VantsTheme

private enum class EsportsNavTab(val label: String) {
    INICIO("Inicio"),
    JUGAR("Jugar"),
    RANKING("Ranking"),
    MONITOREAR("Monitorear"),
    CLUBES("Clubes"),
    OPERADOR("Partidas"),
    MAS("Más"),
}

private enum class SecondaryOverlay {
    NONE,
    LEADERBOARD,
    PROFILE,
    APPROVALS,
    AI_COMMAND,
}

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
    competicion: CompeticionViewModel = viewModel(),
) {
    val comp by competicion.state.collectAsStateWithLifecycle()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val p2 by phase2.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val snackbarHostState = remember { SnackbarHostState() }

    val games = remember { listOf("FF", "WR", "MLBB", "CODM") }
    var activeGameIdx by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var igdbResults by remember { mutableStateOf<List<com.vants.core.android.data.IgdbGameItem>>(emptyList()) }
    val igdbClient = remember { com.vants.core.android.data.IgdbCatalogClient() }
    var selectedNav by remember { mutableStateOf(EsportsNavTab.INICIO) }
    var overlay by remember { mutableStateOf(SecondaryOverlay.NONE) }
    var showMoreSheet by remember { mutableStateOf(false) }

    LaunchedEffect(searchQuery) {
        val q = searchQuery.trim()
        if (q.length < 2) {
            igdbResults = emptyList()
        } else {
            kotlinx.coroutines.delay(300)
            // Solo juegos móviles (Android / iOS): la app no muestra juegos de PC ni de consola.
            igdbResults = igdbClient.searchGames(q, limit = 15, size = "t_thumb")
                .filter { com.vants.app.domain.PlataformasMovil.esMovil(it.platforms) }
                .take(5)
        }
    }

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
            CircularProgressIndicator(color = VantsOrange)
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
                    pendingMfaChallenge = state.pendingMfaChallenge,
                    onGoogleSignIn = { viewModel.signInWithGoogle(context) },
                    onEmailSignIn = viewModel::signInWithEmail,
                    onEmailRegister = viewModel::registerWithEmail,
                    onResolveTotp = viewModel::resolveTotpSignIn,
                    onCancelMfa = viewModel::cancelMfaChallenge,
                )
            }
        }
        return
    }

    fun guardedDecision(priority: Int, subtitle: String, action: () -> Unit) {
        if (VantsPhase2Validator.requiresBiometric(priority) && activity != null) {
            BiometricGate.authenticate(
                activity = activity,
                title = "Confirma tu identidad",
                subtitle = subtitle,
                onSuccess = action,
                onFailure = { /* cancelado */ },
            )
        } else {
            action()
        }
    }

    val approvedTasks = state.tasks.count { it.status == ApprovalStatus.APPROVED }
    val approvedScouting = state.scoutingReports.count { it.status == ApprovalStatus.APPROVED }
    val processedEvents = p2.events.count { it.status.wireValue == "processed" }
    val myScore = VantsPhase2Validator.computeOperatorScore(approvedTasks, approvedScouting, processedEvents)
    val activeGame = games[activeGameIdx]
    val totalPendingAlerts = state.pendingTasksCount + state.pendingScoutingCount

    Scaffold(
        containerColor = VantsColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Box(modifier = Modifier.statusBarsPadding()) {
                VantsEsportsTopHeader(
                    userInitial = (user.displayName?.take(1) ?: "V").uppercase(),
                    pendingAlerts = totalPendingAlerts.coerceAtLeast(2),
                    activeGame = activeGame,
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    onCycleGame = { activeGameIdx = (activeGameIdx + 1) % games.size },
                    onProfileClick = { overlay = SecondaryOverlay.PROFILE },
                    onAlertsClick = { overlay = SecondaryOverlay.APPROVALS },
                )
            }
        },
        bottomBar = {
            val actual = when {
                overlay != SecondaryOverlay.NONE -> null
                selectedNav == EsportsNavTab.INICIO -> PestanaCompeticion.INICIO
                selectedNav == EsportsNavTab.CLUBES -> PestanaCompeticion.SOCIAL
                selectedNav == EsportsNavTab.JUGAR -> PestanaCompeticion.JUGAR
                selectedNav == EsportsNavTab.RANKING -> PestanaCompeticion.RANKING
                else -> null
            }
            BarraCompeticion(actual = actual) { p ->
                if (p == PestanaCompeticion.MAS) {
                    showMoreSheet = true
                } else {
                    overlay = SecondaryOverlay.NONE
                    competicion.abrir(null)
                    selectedNav = when (p) {
                        PestanaCompeticion.INICIO -> EsportsNavTab.INICIO
                        PestanaCompeticion.SOCIAL -> EsportsNavTab.CLUBES
                        PestanaCompeticion.JUGAR -> EsportsNavTab.JUGAR
                        else -> EsportsNavTab.RANKING
                    }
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

            if (igdbResults.isNotEmpty()) {
                Surface(
                    color = Color(0xFF141417),
                    border = BorderStroke(1.dp, Color(0xFF27272A)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Resultados IGDB (vants.cc)", color = VantsOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        igdbResults.forEach { g ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { searchQuery = "" }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(g.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    g.genres.firstOrNull() ?: "#${g.igdbId}",
                                    color = Color(0xFFA1A1AA),
                                    fontSize = 11.sp,
                                )
                            }
                        }
                    }
                }
            }

            when (overlay) {
                SecondaryOverlay.LEADERBOARD -> LeaderboardScreen(
                    state = p2,
                    myUid = user.uid,
                    myScore = myScore,
                    emailVerified = user.emailVerified,
                    onPublish = { phase2.publishScore(user, myScore) },
                )

                SecondaryOverlay.PROFILE -> ProfileScreen(
                    state = state,
                    onOrganizationIdChange = viewModel::updateOrganizationId,
                    onResendVerification = viewModel::resendVerificationEmail,
                    onReloadVerification = viewModel::reloadVerificationStatus,
                    onStartTotpEnrollment = viewModel::startTotpEnrollment,
                    onConfirmTotpEnrollment = viewModel::confirmTotpEnrollment,
                    onCancelTotpEnrollment = viewModel::cancelTotpEnrollment,
                    onUnenrollTotpFactor = viewModel::unenrollTotpFactor,
                    onSignOut = { viewModel.signOut(context) },
                )

                SecondaryOverlay.APPROVALS -> ApprovalQueueScreen(
                    state = state,
                    onDecideTask = { task: AiTaskRecord, decision: ApprovalStatus ->
                        guardedDecision(task.priority, "Decisión HITL de prioridad ${task.priority}") {
                            viewModel.decideTask(task, decision)
                        }
                    },
                )

                SecondaryOverlay.AI_COMMAND -> CommandScreen(
                    state = state,
                    onRoleSelected = viewModel::selectRole,
                    onDomainSelected = viewModel::selectDomainOverride,
                    onPromptChange = viewModel::updatePrompt,
                    onDispatch = viewModel::dispatchPrompt,
                    onOpenApprovals = { overlay = SecondaryOverlay.APPROVALS },
                )

                SecondaryOverlay.NONE -> when (selectedNav) {
                    EsportsNavTab.INICIO -> VantsInicioScreen(
                        operatorName = user.displayName ?: "FE1SS",
                        activeGame = activeGame,
                        leaderboard = p2.leaderboard,
                        onOpenDetails = { overlay = SecondaryOverlay.LEADERBOARD },
                    )

                    EsportsNavTab.JUGAR -> {
                        val elegido = comp.seleccionado?.let { slug -> comp.torneos.firstOrNull { it.slug == slug } }
                        if (elegido != null) {
                            TorneoDetalleScreen(
                                t = elegido,
                                inscritos = comp.inscritos[elegido.slug],
                                urlWeb = competicion.web.urlTorneo(elegido.slug),
                                onVolver = { competicion.abrir(null) },
                            )
                        } else {
                            TorneosScreen(
                                state = comp,
                                onAbrir = competicion::abrir,
                                onReintentar = competicion::recargarTorneos,
                                urlCrear = competicion.web.urlCrearTorneo(),
                            )
                        }
                    }

                    EsportsNavTab.RANKING -> RankingScreen(state = comp, onReintentar = competicion::recargarRanking)

                    EsportsNavTab.OPERADOR -> VantsJugarScreen(
                        activeGame = activeGame,
                        tournamentContent = {
                            TournamentScreen(
                                state = p2,
                                emailVerified = user.emailVerified,
                                onIngest = { draft -> phase2.ingestEvent(user, state.organizationId, state.selectedRole, draft) },
                                onMarkProcessed = { event -> phase2.markProcessed(user, event) },
                            )
                        },
                    )

                    EsportsNavTab.MONITOREAR -> VantsMonitorearScreen(
                        aiCommandContent = {
                            CommandScreen(
                                state = state,
                                onRoleSelected = viewModel::selectRole,
                                onDomainSelected = viewModel::selectDomainOverride,
                                onPromptChange = viewModel::updatePrompt,
                                onDispatch = viewModel::dispatchPrompt,
                                onOpenApprovals = { overlay = SecondaryOverlay.APPROVALS },
                            )
                        },
                        approvalsContent = {
                            ApprovalQueueScreen(
                                state = state,
                                onDecideTask = { task: AiTaskRecord, decision: ApprovalStatus ->
                                    guardedDecision(task.priority, "Decisión HITL de prioridad ${task.priority}") {
                                        viewModel.decideTask(task, decision)
                                    }
                                },
                            )
                        },
                        scoutingContent = {
                            ScoutingScreen(
                                state = state,
                                onDecideReport = { report: ScoutingReportRecord, decision: ApprovalStatus ->
                                    guardedDecision(VantsPhase2Validator.BIOMETRIC_PRIORITY_THRESHOLD, "Scouting de ${report.playerTag}") {
                                        viewModel.decideScoutingReport(report, decision)
                                    }
                                },
                            )
                        },
                    )

                    EsportsNavTab.CLUBES -> VantsClubesScreen(
                        onOpenLeaderboard = { overlay = SecondaryOverlay.LEADERBOARD },
                        onOpenTournaments = {
                            overlay = SecondaryOverlay.NONE
                            selectedNav = EsportsNavTab.JUGAR
                        },
                    )

                    EsportsNavTab.MAS -> Unit
                }
            }
        }
    }

    if (showMoreSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showMoreSheet = false },
            sheetState = sheetState,
            containerColor = Color(0xFF141417),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
            ) {
                MoreSheetRow(Icons.Filled.SportsEsports, "Partidas del operador") {
                    showMoreSheet = false
                    overlay = SecondaryOverlay.NONE
                    selectedNav = EsportsNavTab.OPERADOR
                }
                MoreSheetRow(Icons.Filled.ShowChart, "Monitorear (agentes y scouting)") {
                    showMoreSheet = false
                    overlay = SecondaryOverlay.NONE
                    selectedNav = EsportsNavTab.MONITOREAR
                }
                MoreSheetRow(Icons.Filled.EmojiEvents, "Rango") {
                    showMoreSheet = false
                    overlay = SecondaryOverlay.LEADERBOARD
                }
                MoreSheetRow(Icons.Filled.TrackChanges, "Misiones") {
                    showMoreSheet = false
                    overlay = SecondaryOverlay.NONE
                    selectedNav = EsportsNavTab.OPERADOR
                }
                MoreSheetRow(Icons.Filled.ShoppingBag, "Tienda") {
                    showMoreSheet = false
                    overlay = SecondaryOverlay.PROFILE
                }
                MoreSheetRow(Icons.Filled.Terminal, "VANTS Core AI (6 Agentes + HITL)") {
                    showMoreSheet = false
                    overlay = SecondaryOverlay.AI_COMMAND
                }
                MoreSheetRow(Icons.Filled.Person, "Perfil y Cuenta") {
                    showMoreSheet = false
                    overlay = SecondaryOverlay.PROFILE
                }
                Spacer(Modifier.height(22.dp))
            }
        }
    }
}

@Composable
private fun MoreSheetRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(icon, contentDescription = label, tint = Color.White)
        Text(label, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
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
            .padding(horizontal = 14.dp, vertical = 6.dp),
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
