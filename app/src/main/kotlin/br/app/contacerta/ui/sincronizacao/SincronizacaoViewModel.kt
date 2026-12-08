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
enum class ErroSincronizacao { ACESSO_NAO_MANTIDO, GRAVACAO, SENHA_PERDIDA, NAO_RECONHECIDO, GRAVACAO_PENDENTE }

/** Estado da tela de sincronização por arquivo (spec 002). */
data class SincronizacaoUiState(
    val carregando: Boolean = true,
    val ocupado: Boolean = false,
    val vinculo: VinculoNuvem? = null,
    val erro: ErroSincronizacao? = null,
    /** Arquivo existente já escolhido, à espera da senha. */
    val arquivoEscolhido: String? = null,
    val senhaIncorreta: Boolean = false,
)

/** Cria, liga, atualiza e desliga o arquivo de sincronização na nuvem da própria pessoa. */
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
            recarregar()
        }

        /** Confere o vínculo de novo: ele pode ter mudado em outra tela. Um erro antigo só vale para o mesmo vínculo. */
        fun recarregar() {
            viewModelScope.launch {
                val vinculo = sincronizacao.vinculo()
                _estado.update {
                    when {
                        it.ocupado -> it.copy(carregando = false)
                        it.vinculo == vinculo -> it.copy(carregando = false)
                        else -> it.copy(carregando = false, vinculo = vinculo, erro = null)
                    }
                }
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
            if (senha == null) {
                _estado.update { it.copy(erro = ErroSincronizacao.SENHA_PERDIDA) }
            } else {
                executar { sincronizacao.criar(uri, senha) }
            }
        }

        /** Recebe o arquivo existente escolhido no seletor; a tela passa a pedir a senha dele. */
        fun escolherArquivo(uri: String) = _estado.update { it.copy(arquivoEscolhido = uri, senhaIncorreta = false, erro = null) }

        /** Desiste de ligar ao arquivo escolhido. */
        fun cancelarArquivo() = _estado.update { if (it.ocupado) it else it.copy(arquivoEscolhido = null, senhaIncorreta = false) }

        /** Liga este aparelho ao arquivo escolhido. */
        fun ligar(senha: String) {
            val uri = _estado.value.arquivoEscolhido ?: return
            executar { sincronizacao.ligar(uri, senha) }
        }

        /** Junta as novidades do arquivo e grava os dados atuais nele. */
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
            _estado.update { it.copy(ocupado = true, erro = null, senhaIncorreta = false) }
            viewModelScope.launch {
                val r = acao()
                _estado.update { it.com(r) }
            }
        }

        private fun SincronizacaoUiState.com(r: ResultadoArquivo): SincronizacaoUiState {
            // Com a senha errada, o diálogo continua aberto para tentar de novo.
            if (r == ResultadoArquivo.SenhaIncorreta && arquivoEscolhido != null) return copy(ocupado = false, senhaIncorreta = true)
            val livre = copy(ocupado = false, arquivoEscolhido = null)
            return when (r) {
                is ResultadoArquivo.Ok -> livre.copy(vinculo = r.vinculo)
                is ResultadoArquivo.GravacaoPendente -> livre.copy(vinculo = r.vinculo, erro = ErroSincronizacao.GRAVACAO_PENDENTE)
                ResultadoArquivo.AcessoNaoMantido -> livre.copy(erro = ErroSincronizacao.ACESSO_NAO_MANTIDO)
                ResultadoArquivo.SenhaIncorreta, ResultadoArquivo.NaoReconhecido -> livre.copy(erro = ErroSincronizacao.NAO_RECONHECIDO)
                ResultadoArquivo.Falha -> livre.copy(erro = ErroSincronizacao.GRAVACAO)
            }
        }
    }
