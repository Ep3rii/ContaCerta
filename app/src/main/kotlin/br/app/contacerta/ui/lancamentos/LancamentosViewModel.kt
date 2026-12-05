package br.app.contacerta.ui.lancamentos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.di.Hoje
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.lancamento.ExcluirLancamento
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.domain.repo.CadastroRepository
import br.app.contacerta.domain.repo.FalhaDeGravacaoException
import br.app.contacerta.domain.repo.LancamentoRepository
import br.app.contacerta.ui.periodo.ControlePeriodo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import timber.log.Timber
import javax.inject.Inject

/** Como o valor de um item é exibido. */
enum class TipoItem { ENTRADA, SAIDA, TRANSFERENCIA, MISTO }

/** Linha da lista. Uma transferência criada no app aparece como um único item (FR-001a). */
data class ItemLancamento(
    val id: Id,
    val data: LocalDate,
    val descricao: String,
    val detalhe: String,
    val valor: Money,
    val tipo: TipoItem,
    val futuro: Boolean,
    val transferenciaDePara: Pair<String, String>? = null,
)

data class ListaUiState(
    val carregando: Boolean = true,
    val itens: List<ItemLancamento> = emptyList(),
    val semContas: Boolean = false,
    val confirmandoExclusao: ItemLancamento? = null,
    val periodo: Periodo = Periodo.TODOS,
    val anos: List<Int> = emptyList(),
    /** Há lançamentos em outros períodos, mas nenhum no período escolhido. */
    val vazioSoNoPeriodo: Boolean = false,
    /** Falha ao ler o banco; a tela oferece "Tentar novamente". */
    val erro: Boolean = false,
)

sealed interface EventoLista {
    data class Excluido(
        val excluidos: List<Lancamento>,
    ) : EventoLista

    /** Não foi possível excluir (ex.: armazenamento cheio). */
    data object FalhaExclusao : EventoLista
}

/** Lista básica de lançamentos (US1): mais recentes primeiro, com editar, duplicar e excluir. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class LancamentosViewModel
    @Inject
    constructor(
        lancamentos: LancamentoRepository,
        cadastros: CadastroRepository,
        private val excluirLancamento: ExcluirLancamento,
        private val hoje: Hoje,
        private val controlePeriodo: ControlePeriodo,
    ) : ViewModel() {
        private val confirmando = MutableStateFlow<ItemLancamento?>(null)
        private val _eventos = Channel<EventoLista>(Channel.BUFFERED)
        val eventos = _eventos.receiveAsFlow()

        private val tentativa = MutableStateFlow(0)

        val estado: StateFlow<ListaUiState> =
            tentativa
                .flatMapLatest { lista(lancamentos, cadastros) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ListaUiState())

        private fun lista(
            lancamentos: LancamentoRepository,
            cadastros: CadastroRepository,
        ): Flow<ListaUiState> =
            combine(
                lancamentos.observarTodos(),
                cadastros.observarContas(),
                cadastros.observarCategorias(),
                confirmando,
                controlePeriodo.estado,
            ) { lista, contas, categorias, conf, ep ->
                // US2-6: a lista respeita o período global escolhido em qualquer tela.
                val doPeriodo = lista.filter { ep.periodo.contem(it.data) }
                ListaUiState(
                    carregando = false,
                    itens = paraItens(doPeriodo, contas, categorias, hoje.data()),
                    semContas = contas.none { !it.arquivada },
                    confirmandoExclusao = conf,
                    periodo = ep.periodo,
                    anos = ep.anos,
                    vazioSoNoPeriodo = doPeriodo.isEmpty() && lista.isNotEmpty(),
                )
            }
                .catch { e ->
                    Timber.w(e, "Falha ao carregar lançamentos")
                    emit(ListaUiState(carregando = false, erro = true))
                }

        fun tentarNovamente() {
            tentativa.value++
        }

        fun escolherMes(mes: Int) {
            viewModelScope.launch { controlePeriodo.escolherMes(mes) }
        }

        fun escolherAno(ano: Int) {
            viewModelScope.launch { controlePeriodo.escolherAno(ano) }
        }

        fun pedirExclusao(item: ItemLancamento) {
            confirmando.value = item
        }

        fun cancelarExclusao() {
            confirmando.value = null
        }

        fun confirmarExclusao() {
            val item = confirmando.value ?: return
            confirmando.value = null
            viewModelScope.launch {
                try {
                    val excluidos = excluirLancamento(item.id)
                    if (excluidos.isNotEmpty()) _eventos.send(EventoLista.Excluido(excluidos))
                } catch (e: FalhaDeGravacaoException) {
                    Timber.w(e, "Falha ao excluir lançamento")
                    _eventos.send(EventoLista.FalhaExclusao)
                }
            }
        }

        companion object {
            private const val STOP_TIMEOUT_MS = 5_000L

            /** Converte lançamentos em itens de lista, juntando os dois lados de cada transferência. */
            fun paraItens(
                lista: List<Lancamento>,
                contas: List<Conta>,
                categorias: List<Categoria>,
                hoje: LocalDate,
            ): List<ItemLancamento> {
                val nomeConta = contas.associate { it.id to it.nome }
                val nomeCategoria = categorias.associate { it.id to it.nome }
                val vistos = mutableSetOf<Id>()
                return lista.mapNotNull { l ->
                    val tid = l.transferenciaId
                    if (tid != null && !vistos.add(tid)) return@mapNotNull null
                    val conta = nomeConta[l.contaId].orEmpty()
                    val categoria = nomeCategoria[l.categoriaId].orEmpty()
                    if (tid != null) {
                        val lados = lista.filter { it.transferenciaId == tid }
                        val saida = lados.firstOrNull { it.transfSaida.isPositive } ?: l
                        val origem = nomeConta[saida.contaId].orEmpty()
                        val destino = nomeConta[saida.contaVinculadaId].orEmpty()
                        ItemLancamento(
                            id = saida.id,
                            data = saida.data,
                            descricao = saida.descricao,
                            detalhe = categoria,
                            valor = saida.transfSaida,
                            tipo = TipoItem.TRANSFERENCIA,
                            futuro = saida.data > hoje,
                            transferenciaDePara = origem to destino,
                        )
                    } else {
                        val tipo =
                            when {
                                l.ehTransferencia -> TipoItem.TRANSFERENCIA
                                l.tipo == TipoLancamento.MISTO -> TipoItem.MISTO
                                l.tipo == TipoLancamento.ENTRADA -> TipoItem.ENTRADA
                                else -> TipoItem.SAIDA
                            }
                        val valor =
                            when (tipo) {
                                TipoItem.ENTRADA -> l.entrada
                                TipoItem.SAIDA -> l.saida
                                TipoItem.MISTO -> l.entrada - l.saida
                                TipoItem.TRANSFERENCIA -> l.transfEntrada + l.entrada + l.transfSaida + l.saida
                            }
                        ItemLancamento(l.id, l.data, l.descricao, "$categoria • $conta", valor, tipo, l.data > hoje)
                    }
                }
            }
        }
    }
