package com.vants.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vants.app.data.web.VantsWebClient
import com.vants.app.domain.FilaRanking
import com.vants.app.domain.TorneoVants
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CompeticionState(
    val cargandoTorneos: Boolean = true,
    val torneos: List<TorneoVants> = emptyList(),
    val inscritos: Map<String, Int> = emptyMap(),
    val errorTorneos: String? = null,
    val cargandoRanking: Boolean = true,
    val ranking: List<FilaRanking> = emptyList(),
    val errorRanking: String? = null,
    val seleccionado: String? = null,
)

class CompeticionViewModel(
    private val cliente: VantsWebClient = VantsWebClient(),
) : ViewModel() {
    private val _state = MutableStateFlow(CompeticionState())
    val state: StateFlow<CompeticionState> = _state.asStateFlow()

    val web: VantsWebClient get() = cliente

    init {
        recargarTorneos()
        recargarRanking()
    }

    fun recargarTorneos() {
        _state.update { it.copy(cargandoTorneos = true, errorTorneos = null) }
        viewModelScope.launch {
            runCatching { cliente.torneos() }
                .onSuccess { lista ->
                    _state.update { it.copy(cargandoTorneos = false, torneos = lista) }
                    lista.forEach { t ->
                        launch {
                            val n = cliente.inscritos(t.slug)
                            _state.update { s -> s.copy(inscritos = s.inscritos + (t.slug to n)) }
                        }
                    }
                }
                .onFailure { e -> _state.update { it.copy(cargandoTorneos = false, errorTorneos = e.message ?: "Sin conexión") } }
        }
    }

    fun recargarRanking() {
        _state.update { it.copy(cargandoRanking = true, errorRanking = null) }
        viewModelScope.launch {
            runCatching { cliente.rankingXp() }
                .onSuccess { r -> _state.update { it.copy(cargandoRanking = false, ranking = r) } }
                .onFailure { e -> _state.update { it.copy(cargandoRanking = false, errorRanking = e.message ?: "Sin conexión") } }
        }
    }

    fun abrir(slug: String?) = _state.update { it.copy(seleccionado = slug) }
}
