package com.vants.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vants.app.data.auth.VantsAuthUser
import com.vants.app.data.firestore.VantsPhase2Repository
import com.vants.app.domain.LeaderboardEntryRecord
import com.vants.app.domain.MatchEventDraft
import com.vants.app.domain.MatchEventRecord
import com.vants.app.domain.VantsUserRole
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Phase2UiState(
    val events: List<MatchEventRecord> = emptyList(),
    val leaderboard: List<LeaderboardEntryRecord> = emptyList(),
    val isIngesting: Boolean = false,
    val isPublishing: Boolean = false,
    val processingEventIds: Set<String> = emptySet(),
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

class Phase2ViewModel(
    private val repository: VantsPhase2Repository = VantsPhase2Repository(),
) : ViewModel() {

    private val _state = MutableStateFlow(Phase2UiState())
    val state: StateFlow<Phase2UiState> = _state.asStateFlow()

    private var eventsJob: Job? = null
    private var leaderboardJob: Job? = null
    private var boundUid: String? = null

    fun bind(user: VantsAuthUser?) {
        if (user?.uid == boundUid) return
        boundUid = user?.uid
        eventsJob?.cancel()
        leaderboardJob?.cancel()
        if (user == null) {
            _state.value = Phase2UiState()
            return
        }
        eventsJob = viewModelScope.launch {
            repository.observeMatchEvents(user.uid).collect { list ->
                _state.update { it.copy(events = list) }
            }
        }
        leaderboardJob = viewModelScope.launch {
            repository.observePublicLeaderboard().collect { list ->
                _state.update { it.copy(leaderboard = list) }
            }
        }
    }

    fun clearMessages() {
        _state.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    fun ingestEvent(
        user: VantsAuthUser,
        organizationId: String,
        role: VantsUserRole,
        draft: MatchEventDraft,
    ) {
        if (!user.emailVerified) {
            _state.update { it.copy(errorMessage = "Verifica tu correo antes de registrar eventos (isVerifiedUser).") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isIngesting = true, errorMessage = null) }
            val result = repository.ingestMatchEvent(user.uid, organizationId, role, draft)
            _state.update { s ->
                result.fold(
                    onSuccess = {
                        s.copy(
                            isIngesting = false,
                            statusMessage = "Evento ingerido y tarea de IntelAgent enviada a la cola HITL.",
                        )
                    },
                    onFailure = { e ->
                        s.copy(
                            isIngesting = false,
                            errorMessage = "Firestore rechazó el evento: ${e.localizedMessage ?: "error desconocido"}",
                        )
                    },
                )
            }
        }
    }

    fun markProcessed(user: VantsAuthUser, event: MatchEventRecord) {
        if (!user.emailVerified) {
            _state.update { it.copy(errorMessage = "Verifica tu correo antes de procesar eventos.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(processingEventIds = it.processingEventIds + event.id) }
            val result = repository.markEventProcessed(event)
            _state.update { s ->
                val remaining = s.processingEventIds - event.id
                result.fold(
                    onSuccess = { s.copy(processingEventIds = remaining, statusMessage = "Evento marcado como procesado.") },
                    onFailure = { e ->
                        s.copy(processingEventIds = remaining, errorMessage = e.localizedMessage ?: "No se pudo procesar el evento.")
                    },
                )
            }
        }
    }

    fun publishScore(user: VantsAuthUser, score: Long) {
        if (!user.emailVerified) {
            _state.update { it.copy(errorMessage = "Verifica tu correo antes de publicar tu puntaje.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isPublishing = true, errorMessage = null) }
            val result = repository.upsertLeaderboardEntry(user.uid, user.displayName, score)
            _state.update { s ->
                result.fold(
                    onSuccess = { s.copy(isPublishing = false, statusMessage = "Puntaje publicado en el ranking público.") },
                    onFailure = { e ->
                        s.copy(isPublishing = false, errorMessage = e.localizedMessage ?: "No se pudo publicar el puntaje.")
                    },
                )
            }
        }
    }
}
