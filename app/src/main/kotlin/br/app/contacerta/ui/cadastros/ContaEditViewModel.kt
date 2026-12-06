package br.app.contacerta.ui.cadastros

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.domain.format.MoedaBr
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.domain.repo.CadastroEmUsoException
import br.app.contacerta.domain.repo.CadastroRepository
import br.app.contacerta.domain.repo.FalhaDeGravacaoException
import br.app.contacerta.domain.repo.NomeDuplicadoException
import br.app.contacerta.domain.repo.TipoCadastro
import br.app.contacerta.domain.seed.ListaSugerida
import br.app.contacerta.ui.contas.PALETA_CONTAS
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.util.UUID
import javax.inject.Inject

/** Erros do formulário de conta. */
enum class ErroConta { NOME_OBRIGATORIO, NOME_LONGO, NOME_DUPLICADO, SALDO_INVALIDO, GRAVACAO }

/** Estado do formulário de conta (FR-013). */
data class ContaEditUiState(
    val carregando: Boolean = true,
    val novo: Boolean = true,
    val nome: String = "",
    val tipo: TipoConta = TipoConta.CORRENTE,
    val saldoTexto: String = "",
    val cor: Int = PALETA_CONTAS.first(),
    val icone: String = ListaSugerida.iconePara(TipoConta.CORRENTE),
    val arquivada: Boolean = false,
    val erros: Set<ErroConta> = emptySet(),
    val excluindo: PedidoExclusao? = null,
)

/** Fim da edição: volta para a tela anterior. */
data object ContaConcluida

/** Criação, edição, arquivamento e exclusão com destino de uma conta (US5-2, FR-013, FR-016). */
@HiltViewModel
class ContaEditViewModel
    @Inject
    constructor(
        private val cadastros: CadastroRepository,
        estadoSalvo: SavedStateHandle,
    ) : ViewModel() {
        private val id: Id? = estadoSalvo.get<String>(ARG_ID)
        private var original: Conta? = null
        private val _estado = MutableStateFlow(ContaEditUiState())
        val estado: StateFlow<ContaEditUiState> = _estado
        private val _concluido = Channel<ContaConcluida>(Channel.BUFFERED)
        val concluido = _concluido.receiveAsFlow()

        init {
            viewModelScope.launch {
                val conta = id?.let { i -> cadastros.observarContas().first().firstOrNull { it.id == i } }
                original = conta
                _estado.value =
                    if (conta == null) {
                        ContaEditUiState(carregando = false)
                    } else {
                        ContaEditUiState(
                            carregando = false,
                            novo = false,
                            nome = conta.nome,
                            tipo = conta.tipo,
                            saldoTexto = if (conta.saldoInicial == Money.ZERO) "" else MoedaBr.formatarSemSimbolo(conta.saldoInicial),
                            cor = conta.cor,
                            icone = conta.icone,
                            arquivada = conta.arquivada,
                        )
                    }
            }
        }

        fun alterar(transformacao: (ContaEditUiState) -> ContaEditUiState) {
            _estado.update { transformacao(it).copy(erros = emptySet()) }
        }

        /** Troca o tipo; o ícone acompanha enquanto o usuário não escolheu outro. */
        fun escolherTipo(tipo: TipoConta) {
            alterar { e ->
                val iconeAutomatico = e.icone == ListaSugerida.iconePara(e.tipo)
                e.copy(tipo = tipo, icone = if (iconeAutomatico) ListaSugerida.iconePara(tipo) else e.icone)
            }
        }

        fun salvar() {
            val e = _estado.value
            val erros = mutableSetOf<ErroConta>()
            val nome = e.nome.trim()
            if (nome.isEmpty()) erros += ErroConta.NOME_OBRIGATORIO
            if (nome.length > Conta.NOME_MAX) erros += ErroConta.NOME_LONGO
            val saldo = if (e.saldoTexto.isBlank()) Money.ZERO else MoedaBr.interpretar(e.saldoTexto)
            if (saldo == null ||
                saldo.cents > Money.MAX_LANCAMENTO_CENTS ||
                -saldo.cents > Money.MAX_LANCAMENTO_CENTS
            ) {
                erros += ErroConta.SALDO_INVALIDO
            }
            if (erros.isNotEmpty()) {
                _estado.update { it.copy(erros = erros) }
                return
            }
            viewModelScope.launch {
                val ordem = original?.ordem ?: cadastros.observarContas().first().size
                val conta =
                    Conta(
                        id = id ?: UUID.randomUUID().toString(),
                        nome = nome,
                        tipo = e.tipo,
                        saldoInicial = requireNotNull(saldo),
                        cor = e.cor,
                        icone = e.icone,
                        arquivada = e.arquivada,
                        ordem = ordem,
                    )
                gravar { cadastros.salvarConta(conta) }
            }
        }

        /** Pede a exclusão: conta os lançamentos e oferece as outras contas como destino. */
        fun pedirExclusao() {
            val conta = original ?: return
            viewModelScope.launch {
                val usos = cadastros.contarUsos(TipoCadastro.CONTA, conta.id)
                val destinos = cadastros.observarContas().first().filter { it.id != conta.id && !it.arquivada }.map { it.id to it.nome }
                _estado.update { it.copy(excluindo = PedidoExclusao(conta.id, conta.nome, usos, destinos)) }
            }
        }

        fun cancelarExclusao() {
            _estado.update { it.copy(excluindo = null) }
        }

        fun excluir(destino: Id?) {
            val conta = original ?: return
            _estado.update { it.copy(excluindo = null) }
            viewModelScope.launch { gravar { cadastros.excluir(TipoCadastro.CONTA, conta.id, destino) } }
        }

        /** "Arquivar" no lugar de excluir: preserva o histórico. */
        fun arquivar() {
            val conta = original ?: return
            _estado.update { it.copy(excluindo = null) }
            viewModelScope.launch { gravar { cadastros.salvarConta(conta.copy(arquivada = true)) } }
        }

        private suspend fun gravar(bloco: suspend () -> Unit) {
            try {
                bloco()
                _concluido.send(ContaConcluida)
            } catch (e: NomeDuplicadoException) {
                Timber.i(e, "Nome de conta duplicado")
                _estado.update { it.copy(erros = setOf(ErroConta.NOME_DUPLICADO)) }
            } catch (e: CadastroEmUsoException) {
                Timber.w(e, "Conta em uso sem destino")
                pedirExclusao()
            } catch (e: FalhaDeGravacaoException) {
                Timber.w(e, "Falha ao gravar conta")
                _estado.update { it.copy(erros = setOf(ErroConta.GRAVACAO)) }
            }
        }

        companion object {
            /** Argumento de navegação com o id da conta (ausente = nova conta). */
            const val ARG_ID = "id"
        }
    }
