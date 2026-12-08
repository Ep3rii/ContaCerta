package br.app.contacerta.ui.sincronizacao

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.data.arquivonuvem.ResultadoArquivo
import br.app.contacerta.data.arquivonuvem.SincronizacaoArquivo
import br.app.contacerta.data.arquivonuvem.VinculoNuvem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Falhas mostradas na tela de sincronização. */
enum class ErroSincronizacao { ACESSO_NAO_MANTIDO, GRAVACAO, SENHA_PERDIDA }

/** Estado da tela de sincronização por arquivo (spec 002). */
data class SincronizacaoUiState(
    val carregando: Boolean = true,
    val ocupado: Boolean = false,
    val vinculo: VinculoNuvem? = null,
    val erro: ErroSincronizacao? = null,
)

/** Cria, atualiza e desliga o arquivo de sincronização na nuvem da própria pessoa. */
@HiltViewModel
class SincronizacaoViewModel
    @Inject
    constructor(
        private val sincronizacao: SincronizacaoArquivo,
    ) : ViewModel() {
        private val _estado = MutableStateFlow(SincronizacaoUiState())
        val estado: StateFlow<SincronizacaoUiState> = _estado.asStateFlow()

        /** Senha digitada enquanto o seletor de arquivos está aberto; fica aqui para resistir ao giro da tela. */
        private var senhaPendente: String? = null

        init {
            viewModelScope.launch {
                val vinculo = sincronizacao.vinculo()
                _estado.update { it.copy(carregando = false, vinculo = vinculo) }
            }
        }

        /** Guarda a senha antes de abrir o seletor de arquivos. */
        fun prepararCriacao(senha: String) {
            senhaPendente = senha
            _estado.update { it.copy(erro = null) }
        }

        /** Recebe o documento criado no seletor. */
        fun criar(uri: String) {
            val senha = senhaPendente
            senhaPendente = null
            // O sistema encerrou o app com o seletor aberto: a senha se perdeu e precisa ser digitada de novo.
            if (senha ==
                null
            ) {
                _estado.update { it.copy(erro = ErroSincronizacao.SENHA_PERDIDA) }
            } else {
                executar { sincronizacao.criar(uri, senha) }
            }
        }

        /** Grava os dados atuais no arquivo. */
        fun atualizar() = executar { sincronizacao.atualizar() }

        /** Desliga neste aparelho, mantendo os dados e o arquivo. */
        fun desligar() {
            viewModelScope.launch {
                sincronizacao.desligar()
                _estado.update { it.copy(vinculo = null, erro = null) }
            }
        }

        private fun executar(acao: suspend () -> ResultadoArquivo) {
            if (_estado.value.ocupado) return
            _estado.update { it.copy(ocupado = true, erro = null) }
            viewModelScope.launch {
                val r = acao()
                _estado.update {
                    when (r) {
                        is ResultadoArquivo.Ok -> it.copy(ocupado = false, vinculo = r.vinculo)
                        ResultadoArquivo.AcessoNaoMantido -> it.copy(ocupado = false, erro = ErroSincronizacao.ACESSO_NAO_MANTIDO)
                        ResultadoArquivo.Falha -> it.copy(ocupado = false, erro = ErroSincronizacao.GRAVACAO)
                    }
                }
            }
        }
    }
