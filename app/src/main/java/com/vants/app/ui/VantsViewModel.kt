package com.vants.app.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vants.app.data.ai.VantsAndroidOrchestrator
import com.vants.app.data.auth.VantsAuthRepository
import com.vants.app.data.auth.VantsAuthUser
import com.vants.app.data.firebase.VantsFirebaseConfig
import com.vants.app.data.firestore.VantsHitlRepository
import com.vants.app.domain.AgentDomain
import com.vants.app.domain.AiTaskRecord
import com.vants.app.domain.ApprovalStatus
import com.vants.app.domain.ScoutingReportRecord
import com.vants.app.domain.VantsUserRole
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class VantsTab(val labelEs: String) {
    COMMAND("Consola"),
    APPROVALS("Cola HITL"),
    SCOUTING("Scouting"),
    TOURNAMENTS("Torneos"),
    LEADERBOARD("Ranking"),
    PROFILE("Android"),
}

data class VantsUiState(
    val isAuthLoading: Boolean = true,
    val isAuthBusy: Boolean = false,
    val user: VantsAuthUser? = null,
    val selectedTab: VantsTab = VantsTab.COMMAND,
    val selectedRole: VantsUserRole = VantsUserRole.HEAD_COACH,
    val selectedDomainOverride: AgentDomain? = null,
    val organizationId: String = VantsFirebaseConfig.DEFAULT_ORGANIZATION_ID,
    val promptText: String = "",
    val isDispatching: Boolean = false,
    val tasks: List<AiTaskRecord> = emptyList(),
    val scoutingReports: List<ScoutingReportRecord> = emptyList(),
    val pendingDecisionIds: Set<String> = emptySet(),
    val lastModelUsed: String? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
) {
    val pendingTasksCount: Int
        get() = tasks.count { it.status == ApprovalStatus.PENDING_APPROVAL }

    val pendingScoutingCount: Int
        get() = scoutingReports.count { it.status == ApprovalStatus.PENDING_APPROVAL }
}

class VantsViewModel(
    private val authRepository: VantsAuthRepository = VantsAuthRepository(),
    private val hitlRepository: VantsHitlRepository = VantsHitlRepository(),
    private val orchestrator: VantsAndroidOrchestrator = VantsAndroidOrchestrator(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(VantsUiState())
    val uiState: StateFlow<VantsUiState> = _uiState.asStateFlow()

    private var tasksJob: Job? = null
    private var scoutingJob: Job? = null

    init {
        viewModelScope.launch {
            authRepository.authState.collect { user ->
                _uiState.update {
                    it.copy(
                        isAuthLoading = false,
                        user = user,
                        tasks = if (user == null) emptyList() else it.tasks,
                        scoutingReports = if (user == null) emptyList() else it.scoutingReports,
                    )
                }
                if (user != null) {
                    startRealtimeSync(user)
                } else {
                    stopRealtimeSync()
                }
            }
        }
    }

    private fun startRealtimeSync(user: VantsAuthUser) {
        stopRealtimeSync()

        if (user.emailVerified) {
            viewModelScope.launch {
                hitlRepository.ensureAndroidUserProfile(user)
            }
        }

        tasksJob = viewModelScope.launch {
            hitlRepository.observeAiTasks(user.uid).collect { tasks ->
                _uiState.update { it.copy(tasks = tasks) }
            }
        }

        scoutingJob = viewModelScope.launch {
            hitlRepository.observeScoutingReports(user.uid).collect { reports ->
                _uiState.update { it.copy(scoutingReports = reports) }
            }
        }
    }

    private fun stopRealtimeSync() {
        tasksJob?.cancel()
        scoutingJob?.cancel()
        tasksJob = null
        scoutingJob = null
    }

    fun selectTab(tab: VantsTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun selectRole(role: VantsUserRole) {
        _uiState.update { it.copy(selectedRole = role) }
    }

    fun selectDomainOverride(domain: AgentDomain?) {
        _uiState.update { it.copy(selectedDomainOverride = domain) }
    }

    fun updateOrganizationId(orgId: String) {
        _uiState.update { it.copy(organizationId = orgId.take(80)) }
    }

    fun updatePrompt(text: String) {
        _uiState.update { it.copy(promptText = text.take(2000)) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    fun signInWithGoogle(activityContext: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, errorMessage = null) }
            val result = authRepository.signInWithGoogle(activityContext)
            _uiState.update { state ->
                result.fold(
                    onSuccess = {
                        state.copy(
                            isAuthBusy = false,
                            statusMessage = "Sesión Google iniciada en Núcleo VANTS Android.",
                        )
                    },
                    onFailure = { error ->
                        state.copy(
                            isAuthBusy = false,
                            errorMessage = error.localizedMessage ?: "No se pudo iniciar sesión con Google.",
                        )
                    },
                )
            }
        }
    }

    fun signInWithEmail(email: String, password: String) {
        if (email.isBlank() || password.length < 6) {
            _uiState.update { it.copy(errorMessage = "Ingresa un correo válido y contraseña de al menos 6 caracteres.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, errorMessage = null) }
            val result = authRepository.signInWithEmail(email, password)
            _uiState.update { state ->
                result.fold(
                    onSuccess = { state.copy(isAuthBusy = false, statusMessage = "Bienvenido a Núcleo VANTS Android.") },
                    onFailure = { err ->
                        state.copy(
                            isAuthBusy = false,
                            errorMessage = err.localizedMessage ?: "Error al iniciar sesión.",
                        )
                    },
                )
            }
        }
    }

    fun registerWithEmail(displayName: String, email: String, password: String) {
        if (displayName.isBlank() || email.isBlank() || password.length < 6) {
            _uiState.update {
                it.copy(errorMessage = "Completa nombre, correo y una contraseña de al menos 6 caracteres.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, errorMessage = null) }
            val result = authRepository.registerWithEmail(displayName, email, password)
            _uiState.update { state ->
                result.fold(
                    onSuccess = {
                        state.copy(
                            isAuthBusy = false,
                            statusMessage = "Cuenta creada. Revisa tu correo para verificar tu identidad antes de escribir en Firestore.",
                        )
                    },
                    onFailure = { err ->
                        state.copy(
                            isAuthBusy = false,
                            errorMessage = err.localizedMessage ?: "No se pudo registrar la cuenta.",
                        )
                    },
                )
            }
        }
    }

    fun resendVerificationEmail() {
        viewModelScope.launch {
            val result = authRepository.resendVerificationEmail()
            _uiState.update { state ->
                result.fold(
                    onSuccess = { state.copy(statusMessage = "Correo de verificación reenviado.") },
                    onFailure = { err ->
                        state.copy(errorMessage = err.localizedMessage ?: "No se pudo reenviar el correo.")
                    },
                )
            }
        }
    }

    fun reloadVerificationStatus() {
        viewModelScope.launch {
            val result = authRepository.reloadAndRefreshToken()
            result.fold(
                onSuccess = { refreshedUser ->
                    _uiState.update { state ->
                        state.copy(
                            user = refreshedUser,
                            statusMessage = if (refreshedUser.emailVerified) {
                                "Correo verificado. Escrituras HITL habilitadas en Firestore."
                            } else {
                                "Tu correo aún figura sin verificar. Abre el enlace en tu bandeja y vuelve a tocar este botón."
                            },
                        )
                    }
                    if (refreshedUser.emailVerified) {
                        hitlRepository.ensureAndroidUserProfile(refreshedUser)
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(errorMessage = err.localizedMessage ?: "No se pudo actualizar el estado de verificación.")
                    }
                },
            )
        }
    }

    fun signOut(context: Context) {
        viewModelScope.launch {
            stopRealtimeSync()
            authRepository.signOut(context)
            _uiState.update {
                VantsUiState(
                    isAuthLoading = false,
                    statusMessage = "Sesión cerrada en este dispositivo Android.",
                )
            }
        }
    }

    fun dispatchPrompt() {
        val current = _uiState.value
        val user = current.user ?: return
        val prompt = current.promptText.trim()
        if (prompt.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Escribe una orden operativa para los agentes Android.") }
            return
        }
        if (!user.emailVerified) {
            _uiState.update {
                it.copy(
                    errorMessage = "Debes verificar tu correo antes de crear tareas HITL (regla isVerifiedUser en firestore.rules)."
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isDispatching = true, errorMessage = null) }
            try {
                val orgId = current.organizationId.trim().ifEmpty { VantsFirebaseConfig.DEFAULT_ORGANIZATION_ID }
                val output = orchestrator.orchestrate(
                    prompt = prompt,
                    organizationId = orgId,
                    userRole = current.selectedRole,
                    forcedDomain = current.selectedDomainOverride,
                )
                val persisted = hitlRepository.createTaskAndOptionalScouting(
                    ownerUid = user.uid,
                    output = output,
                )
                persisted.fold(
                    onSuccess = { bundle ->
                        val suffix = if (bundle.scoutingReportId != null) {
                            " + reporte de scouting vinculado."
                        } else {
                            "."
                        }
                        _uiState.update {
                            it.copy(
                                isDispatching = false,
                                promptText = "",
                                lastModelUsed = output.modelUsed,
                                selectedTab = VantsTab.APPROVALS,
                                statusMessage = "${output.targetAgent.agentName} envió la tarea a cola HITL (${output.modelUsed})$suffix",
                            )
                        }
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(
                                isDispatching = false,
                                errorMessage = "Firestore rechazó la escritura: ${err.localizedMessage ?: "error desconocido"}",
                            )
                        }
                    },
                )
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isDispatching = false,
                        errorMessage = error.localizedMessage ?: "Error al ejecutar el orquestador Android.",
                    )
                }
            }
        }
    }

    fun decideTask(task: AiTaskRecord, decision: ApprovalStatus) {
        val user = _uiState.value.user ?: return
        if (!user.emailVerified) {
            _uiState.update {
                it.copy(errorMessage = "Verifica tu correo antes de aprobar o rechazar tareas HITL.")
            }
            return
        }
        if (task.status.isTerminal) return

        viewModelScope.launch {
            _uiState.update { it.copy(pendingDecisionIds = it.pendingDecisionIds + task.id) }
            val result = hitlRepository.decideTask(task, decision)
            _uiState.update { state ->
                val remaining = state.pendingDecisionIds - task.id
                result.fold(
                    onSuccess = {
                        state.copy(
                            pendingDecisionIds = remaining,
                            statusMessage = "Tarea marcada como ${decision.labelEs.lowercase()} (bloqueo terminal HITL aplicado).",
                        )
                    },
                    onFailure = { err ->
                        state.copy(
                            pendingDecisionIds = remaining,
                            errorMessage = err.localizedMessage ?: "No se pudo actualizar el estado HITL.",
                        )
                    },
                )
            }
        }
    }

    fun decideScoutingReport(report: ScoutingReportRecord, decision: ApprovalStatus) {
        val user = _uiState.value.user ?: return
        if (!user.emailVerified) {
            _uiState.update {
                it.copy(errorMessage = "Verifica tu correo antes de aprobar o rechazar reportes de scouting.")
            }
            return
        }
        if (report.status.isTerminal) return

        viewModelScope.launch {
            _uiState.update { it.copy(pendingDecisionIds = it.pendingDecisionIds + report.id) }
            val result = hitlRepository.decideScoutingReport(report, decision)
            _uiState.update { state ->
                val remaining = state.pendingDecisionIds - report.id
                result.fold(
                    onSuccess = {
                        state.copy(
                            pendingDecisionIds = remaining,
                            statusMessage = "Scouting de ${report.playerTag}: ${decision.labelEs.lowercase()} (bloqueo terminal).",
                        )
                    },
                    onFailure = { err ->
                        state.copy(
                            pendingDecisionIds = remaining,
                            errorMessage = err.localizedMessage ?: "No se pudo actualizar el reporte de scouting.",
                        )
                    },
                )
            }
        }
    }
}
