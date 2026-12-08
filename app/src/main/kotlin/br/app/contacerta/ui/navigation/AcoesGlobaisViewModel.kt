package br.app.contacerta.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.data.log.RegistroDeEventos
import br.app.contacerta.domain.lancamento.DesfazerExclusao
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.repo.FalhaDeGravacaoException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Ações que precisam sobreviver à troca de tela, como o "Desfazer" de uma exclusão (FR-003): vive no
 * escopo da Activity, não no da tela que originou a ação.
 */
@HiltViewModel
class AcoesGlobaisViewModel
    @Inject
    constructor(
        private val desfazerExclusao: DesfazerExclusao,
    ) : ViewModel() {
        private val _falhas = Channel<Unit>(Channel.BUFFERED)

        /** Emite quando não foi possível desfazer (ex.: armazenamento cheio); a tela avisa o usuário. */
        val falhas = _falhas.receiveAsFlow()

        fun desfazer(excluidos: List<Lancamento>) {
            viewModelScope.launch {
                try {
                    desfazerExclusao(excluidos)
                } catch (e: FalhaDeGravacaoException) {
                    RegistroDeEventos.aviso("falha_desfazer_exclusao", e)
                    _falhas.send(Unit)
                }
            }
        }
    }
