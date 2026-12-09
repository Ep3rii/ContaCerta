package br.app.contacerta.ui.sincronizacao

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.data.arquivonuvem.DecisaoExclusao
import br.app.contacerta.data.arquivonuvem.ResultadoArquivo
import br.app.contacerta.data.arquivonuvem.SincronizacaoArquivo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Cria, liga, atualiza, troca e desliga o arquivo de sincronização na nuvem da própria pessoa. */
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
                combine(sincronizacao.vinculoAtual, sincronizacao.emAndamento, sincronizacao.temAlteracoes, ::Triple).collect { (v, a, t) ->
                    _estado.update {
                        // Uma sincronização que deu certo, mesmo automática, encerra a falha que estava na tela.
                        val resolvido = v?.ultimaGravacao != it.vinculo?.ultimaGravacao
                        it.copy(
                            carregando = false,
                            vinculo = v,
                            emAndamento = a,
                            temAlteracoes = t,
                            falha = it.falha.takeUnless { resolvido },
                        )
                    }
                }
            }
        }

        /** Guarda a senha antes de abrir o seletor de arquivos. */
        fun prepararCriacao(senha: String) {
            senhaPendente = senha
            _estado.update { it.copy(falha = null) }
        }

        /** Recebe o documento criado no seletor. */
        fun criar(uri: String) {
            val senha = senhaPendente
            senhaPendente = null
            // O sistema encerrou o app com o seletor aberto: a senha se perdeu e precisa ser digitada de novo.
            if (senha == null) {
                _estado.update { it.copy(falha = ErroSincronizacao.SENHA_PERDIDA) }
            } else {
                executar { sincronizacao.criar(uri, senha) }
            }
        }

        /** Recebe o arquivo existente escolhido no seletor; a tela passa a pedir a senha dele. */
        fun escolherArquivo(uri: String): Unit = _estado.update { it.copy(arquivoEscolhido = uri, senhaIncorreta = false, falha = null) }

        /** Desiste de ligar ao arquivo escolhido. */
        fun cancelarArquivo(): Unit = _estado.update { if (it.ocupado) it else it.copy(arquivoEscolhido = null, senhaIncorreta = false) }

        /** Liga este aparelho ao arquivo escolhido. */
        fun ligar(senha: String) {
            val uri = _estado.value.arquivoEscolhido ?: return
            executar { sincronizacao.ligar(uri, senha) }
        }

        /** Junta as novidades do arquivo e grava os dados atuais nele. */
        fun atualizar(): Unit = executar { sincronizacao.atualizar() }

        /** O arquivo apagaria muitos lançamentos: mantém os deste aparelho ou aceita a exclusão. */
        fun decidirExclusao(decisao: DecisaoExclusao): Unit = executar { sincronizacao.atualizar(decisao) }

        /** A senha foi trocada em outro aparelho: pede a nova para o mesmo arquivo. */
        fun digitarSenhaNova() {
            _estado.value.vinculo?.let { escolherArquivo(it.uri) }
        }

        /** Protege o arquivo com outra senha. */
        fun trocarSenha(nova: String): Unit = executar { sincronizacao.trocarSenha(nova) }

        /** Desliga neste aparelho, mantendo os dados e o arquivo. */
        fun desligar() {
            viewModelScope.launch {
                sincronizacao.desligar()
                _estado.update { it.copy(falha = null) }
            }
        }

        /** Apaga o arquivo do serviço e desliga; os dados do aparelho ficam. */
        fun apagarArquivo() {
            viewModelScope.launch {
                val apagado = sincronizacao.apagarArquivo()
                _estado.update { it.copy(falha = ErroSincronizacao.NAO_APAGADO.takeUnless { apagado }) }
            }
        }

        private fun executar(acao: suspend () -> ResultadoArquivo) {
            if (_estado.value.ocupado) return
            _estado.update { it.copy(ocupado = true, falha = null, senhaIncorreta = false) }
            viewModelScope.launch {
                val r = acao()
                _estado.update { it.com(r) }
            }
        }

        private fun SincronizacaoUiState.com(r: ResultadoArquivo): SincronizacaoUiState {
            // Com a senha errada, o diálogo continua aberto para tentar de novo.
            if (r == ResultadoArquivo.SenhaIncorreta && arquivoEscolhido != null) return copy(ocupado = false, senhaIncorreta = true)
            val falha =
                when (r) {
                    is ResultadoArquivo.Ok -> null
                    is ResultadoArquivo.GravacaoPendente -> ErroSincronizacao.GRAVACAO_PENDENTE
                    ResultadoArquivo.AcessoNaoMantido -> ErroSincronizacao.ACESSO_NAO_MANTIDO
                    ResultadoArquivo.SenhaIncorreta -> ErroSincronizacao.SENHA_TROCADA
                    ResultadoArquivo.NaoReconhecido -> ErroSincronizacao.NAO_RECONHECIDO
                    is ResultadoArquivo.ExclusaoEmMassa -> ErroSincronizacao.EXCLUSAO_EM_MASSA
                    ResultadoArquivo.SemAcesso -> ErroSincronizacao.SEM_ACESSO
                    ResultadoArquivo.Falha -> ErroSincronizacao.GRAVACAO
                }
            return copy(ocupado = false, arquivoEscolhido = null, falha = falha)
        }
    }
