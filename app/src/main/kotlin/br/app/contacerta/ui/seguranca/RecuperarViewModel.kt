package br.app.contacerta.ui.seguranca

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.data.repo.LancamentosExcluidos
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Lista as exclusões e traz de volta as escolhidas. */
@HiltViewModel
class RecuperarViewModel
    @Inject
    constructor(
        private val excluidos: LancamentosExcluidos,
    ) : ViewModel() {
        private val _estado = MutableStateFlow(RecuperarUiState())
        val estado: StateFlow<RecuperarUiState> = _estado.asStateFlow()

        /** Lê as exclusões de novo, ao abrir a janela. */
        fun carregar() {
            viewModelScope.launch { _estado.value = RecuperarUiState(false, excluidos.listar()) }
        }

        fun recuperar(instante: Long) {
            viewModelScope.launch {
                val quantos = excluidos.recuperar(instante)
                _estado.value = RecuperarUiState(false, excluidos.listar(), quantos)
            }
        }
    }
