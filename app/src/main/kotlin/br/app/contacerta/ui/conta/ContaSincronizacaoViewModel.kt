package br.app.contacerta.ui.conta

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.data.sync.AuthRepository
import br.app.contacerta.data.sync.ExcluirContaRepository
import br.app.contacerta.data.sync.ResultadoExclusao
import br.app.contacerta.data.sync.SessaoNuvem
import br.app.contacerta.data.sync.StatusSync
import br.app.contacerta.data.sync.StatusSyncRepository
import br.app.contacerta.data.sync.SyncScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Estado da tela "Conta e sincronização". */
data class ContaUiState(
    val nuvemDisponivel: Boolean,
    val sessao: SessaoNuvem = SessaoNuvem.Carregando,
    val status: StatusSync = StatusSync(emAndamento = false, pendentes = 0, log = emptyList()),
    val excluindo: Boolean = false,
    val falhaExclusao: ResultadoExclusao? = null,
)

/** Conta, indicador de sincronização, "Sincronizar agora" e saída (T145, FR-031, US7-6). */
@HiltViewModel
class ContaSincronizacaoViewModel
    @Inject
    constructor(
        private val auth: AuthRepository,
        statusSync: StatusSyncRepository,
        private val scheduler: SyncScheduler,
        private val excluirConta: ExcluirContaRepository,
    ) : ViewModel() {
        private val exclusao = MutableStateFlow<Pair<Boolean, ResultadoExclusao?>>(false to null)

        val estado: StateFlow<ContaUiState> =
            combine(auth.sessao, statusSync.status, exclusao) { sessao, status, (excluindo, falha) ->
                ContaUiState(auth.nuvemDisponivel, sessao, status, excluindo, falha)
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(PARADA_MS), ContaUiState(auth.nuvemDisponivel))

        /** "Excluir minha conta" depois da dupla confirmação; os dados locais só somem após o 200 da nuvem. */
        fun excluir() {
            if (exclusao.value.first) return
            viewModelScope.launch {
                exclusao.value = true to null
                val r = excluirConta.excluir()
                exclusao.value = false to r.takeIf { it != ResultadoExclusao.EXCLUIDA }
            }
        }

        fun sincronizarAgora() = scheduler.sincronizarAgora()

        /** Sai da conta, mantendo ou apagando os dados deste aparelho. */
        fun sair(apagarDados: Boolean) {
            viewModelScope.launch { auth.sair(apagarDados) }
        }

        private companion object {
            const val PARADA_MS = 5_000L
        }
    }
