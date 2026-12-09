package br.app.contacerta.ui.mais

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.data.log.RegistroDeEventos
import br.app.contacerta.domain.model.ConfigUsuario
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.repo.ConfigRepository
import br.app.contacerta.domain.repo.FalhaDeGravacaoException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Ajuste das metas da regra 50/30/20 (US6-5, FR-019). */
@HiltViewModel
class MetasViewModel
    @Inject
    constructor(
        private val config: ConfigRepository,
    ) : ViewModel() {
        private val _estado = MutableStateFlow(MetasUiState())
        val estado: StateFlow<MetasUiState> = _estado
        private val _salvo = Channel<Unit>(Channel.BUFFERED)
        val salvo = _salvo.receiveAsFlow()

        init {
            viewModelScope.launch { preencher(config.observar().first()) }
        }

        private fun preencher(c: ConfigUsuario) {
            val nomes =
                listOf(FaixaRegra.NECESSIDADES, FaixaRegra.DESEJOS, FaixaRegra.FUTURO).mapNotNull { f ->
                    c.nome(f)?.let { f to it }
                }
            _estado.value =
                MetasUiState(
                    false,
                    c.metaNecessidadesPct.toString(),
                    c.metaDesejosPct.toString(),
                    c.metaFuturoPct.toString(),
                    nomes.toMap(),
                )
        }

        fun alterar(
            faixa: FaixaRegra,
            texto: String,
        ) {
            val numero = texto.filter { it.isDigit() }.take(MAX_DIGITOS)
            _estado.update {
                when (faixa) {
                    FaixaRegra.NECESSIDADES -> it.copy(necessidades = numero)
                    FaixaRegra.DESEJOS -> it.copy(desejos = numero)
                    FaixaRegra.FUTURO -> it.copy(futuro = numero)
                    FaixaRegra.NENHUMA -> it
                }.copy(erroGravacao = false)
            }
        }

        /** Troca o nome da [faixa]; vazio volta ao padrão ao salvar (spec 008). */
        fun renomear(
            faixa: FaixaRegra,
            texto: String,
        ) {
            if (faixa == FaixaRegra.NENHUMA) return
            _estado.update { it.copy(nomes = it.nomes + (faixa to texto.take(ConfigUsuario.NOME_MAX)), erroGravacao = false) }
        }

        /** Volta os campos para 50/30/20 e os nomes padrão (sem salvar). */
        fun restaurarPadrao(): Unit = preencher(ConfigUsuario())

        fun salvar() {
            val c = _estado.value.config?.takeIf { it.valida } ?: return
            viewModelScope.launch {
                try {
                    config.salvar(c)
                    _salvo.send(Unit)
                } catch (e: FalhaDeGravacaoException) {
                    RegistroDeEventos.aviso("falha_salvar_metas", e)
                    _estado.update { it.copy(erroGravacao = true) }
                }
            }
        }

        private companion object {
            const val MAX_DIGITOS = 3
        }
    }
