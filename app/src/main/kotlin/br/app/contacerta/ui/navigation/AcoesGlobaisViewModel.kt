package br.app.contacerta.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.data.log.RegistroDeEventos
import br.app.contacerta.domain.lancamento.DesfazerExclusao
import br.app.contacerta.domain.lancamento.ExcluirLancamento
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.repo.FalhaDeGravacaoException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Ações que precisam sobreviver à troca de tela, como o "Desfazer" de uma exclusão (FR-003) ou de um lançamento
 * novo (spec 019): vive no
 * escopo da Activity, não no da tela que originou a ação.
 */
@HiltViewModel
class AcoesGlobaisViewModel
    @Inject
    constructor(
        private val desfazerExclusao: DesfazerExclusao,
        private val excluirLancamento: ExcluirLancamento,
    ) : ViewModel() {
        private val _falhas = Channel<Unit>(Channel.BUFFERED)

        /** Emite quando não foi possível desfazer (ex.: armazenamento cheio); a tela avisa o usuário. */
        val falhas = _falhas.receiveAsFlow()

        /** "Desfazer" de um lançamento novo (spec 019, O5): exclui o que acabou de ser criado, os dois lados numa transferência. */
        fun desfazerCriacao(id: Id) {
            viewModelScope.launch {
                try {
                    excluirLancamento(id)
                } catch (e: FalhaDeGravacaoException) {
                    RegistroDeEventos.aviso("falha_desfazer_criacao", e)
                    _falhas.send(Unit)
                }
            }
        }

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
