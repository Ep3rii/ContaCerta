package br.app.contacerta.ui.lancamentos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.insertSeparators
import androidx.paging.map
import br.app.contacerta.arquivos.ArquivosDoAparelho
import br.app.contacerta.data.repo.ConsultaLancamentosRepository
import br.app.contacerta.data.repo.ExportacaoRepository
import br.app.contacerta.data.repo.FormatoExportacao
import br.app.contacerta.di.Agora
import br.app.contacerta.di.Hoje
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.filter.CampoOrdenacao
import br.app.contacerta.domain.filter.FiltroLancamentos
import br.app.contacerta.domain.filter.Ordenacao
import br.app.contacerta.domain.filter.TotaisFiltro
import br.app.contacerta.domain.lancamento.ExcluirLancamento
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.domain.repo.CadastroRepository
import br.app.contacerta.domain.repo.FalhaDeGravacaoException
import br.app.contacerta.ui.contas.NavegacaoLista
import br.app.contacerta.ui.periodo.ControlePeriodo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import timber.log.Timber
import java.io.IOException
import java.io.OutputStream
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

/** Elemento da lista paginada: cabeçalho de dia (US3-6) ou lançamento. */
sealed interface LinhaLista {
    data class Cabecalho(
        val data: LocalDate,
    ) : LinhaLista

    data class Item(
        val item: ItemLancamento,
    ) : LinhaLista
}

/** Estado da tela de lançamentos (US1 + US3). Os itens chegam paginados em [LancamentosViewModel.linhas]. */
data class ListaUiState(
    val carregando: Boolean = true,
    val semContas: Boolean = false,
    val confirmandoExclusao: ItemLancamento? = null,
    val periodo: Periodo = Periodo.TODOS,
    val anos: List<Int> = emptyList(),
    val filtro: FiltroLancamentos = FiltroLancamentos.VAZIO,
    val ordenacao: Ordenacao = Ordenacao.PADRAO,
    val totais: TotaisFiltro = TotaisFiltro(0, Money.ZERO, Money.ZERO),
    val contas: List<Conta> = emptyList(),
    val categorias: List<Categoria> = emptyList(),
    val grupos: List<Grupo> = emptyList(),
    /** Falha ao ler o banco; a tela oferece "Tentar novamente". */
    val erro: Boolean = false,
) {
    /** Existe algum lançamento em algum período (para escolher a mensagem de lista vazia). */
    val temLancamentos: Boolean get() = anos.isNotEmpty()
}

sealed interface EventoLista {
    data class Excluido(
        val excluidos: List<Lancamento>,
    ) : EventoLista

    /** Não foi possível excluir (ex.: armazenamento cheio). */
    data object FalhaExclusao : EventoLista

    /** Arquivo exportado e salvo onde o usuário escolheu (FR-024). */
    data class Exportado(
        val linhas: Int,
    ) : EventoLista

    /** Arquivo pronto para o compartilhamento do Android. */
    data class Compartilhar(
        val uri: String,
        val tipoMime: String,
    ) : EventoLista

    /** Não foi possível exportar. */
    data object FalhaExportacao : EventoLista
}

/** Critérios da consulta que, ao mudar, recarregam a lista paginada. */
private data class Consulta(
    val filtro: FiltroLancamentos,
    val ordenacao: Ordenacao,
    val periodo: Periodo,
)

/**
 * Lista de lançamentos (US1, US3): período global, busca, filtros combinados, ordenação, totais do rodapé
 * e paginação com cabeçalhos por dia. Editar, duplicar e excluir continuam como na US1.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class LancamentosViewModel
    @Inject
    constructor(
        private val consulta: ConsultaLancamentosRepository,
        private val cadastros: CadastroRepository,
        private val excluirLancamento: ExcluirLancamento,
        private val hoje: Hoje,
        private val controlePeriodo: ControlePeriodo,
        private val exportacao: ExportacaoRepository,
        private val arquivos: ArquivosDoAparelho,
        private val agora: Agora,
        private val navegacao: NavegacaoLista,
    ) : ViewModel() {
        private val confirmando = MutableStateFlow<ItemLancamento?>(null)
        private val criterios = MutableStateFlow(FiltroLancamentos.VAZIO to Ordenacao.PADRAO)
        private val tentativa = MutableStateFlow(0)
        private val _eventos = Channel<EventoLista>(Channel.BUFFERED)
        val eventos = _eventos.receiveAsFlow()

        private val consultaAtual: Flow<Consulta> =
            combine(criterios, controlePeriodo.estado) { (f, o), ep -> Consulta(f, o, ep.periodo) }.distinctUntilChanged()

        private val nomes: Flow<Pair<Map<Id, String>, Map<Id, String>>> =
            combine(cadastros.observarContas(), cadastros.observarCategorias()) { c, cat ->
                c.associate { it.id to it.nome } to cat.associate { it.id to it.nome }
            }

        /** Linhas paginadas da lista; cabeçalhos de dia só na ordenação por data. */
        val linhas: Flow<PagingData<LinhaLista>> =
            combine(tentativa, consultaAtual) { _, c -> c }
                .flatMapLatest { c ->
                    combine(consulta.paginar(c.filtro, c.periodo, c.ordenacao), nomes) { pagina, (contas, categorias) ->
                        val dia = hoje.data()
                        val itens = pagina.map { LinhaLista.Item(paraItem(it, contas, categorias, dia)) as LinhaLista }
                        if (c.ordenacao.campo == CampoOrdenacao.DATA) comCabecalhos(itens) else itens
                    }
                }.cachedIn(viewModelScope)

        init {
            // Card de conta tocado na aba Contas (US5-6): a lista abre filtrada só por aquela conta.
            viewModelScope.launch {
                navegacao.contaPendente.filterNotNull().collect { id ->
                    criterios.update { (_, o) -> FiltroLancamentos(contaId = id) to o }
                    navegacao.atendido()
                }
            }
        }

        /** `true` quando a aba Mais pediu para abrir o menu "Exportar". */
        val exportacaoPendente: StateFlow<Boolean> = navegacao.exportacaoPendente

        /** O menu "Exportar" foi aberto pelo pedido da aba Mais. */
        fun exportacaoAtendida() = navegacao.exportacaoAtendida()

        val estado: StateFlow<ListaUiState> =
            tentativa
                .flatMapLatest { estadoDaTela() }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ListaUiState())

        private fun estadoDaTela(): Flow<ListaUiState> =
            combine(
                consultaAtual.flatMapLatest { c -> consulta.observarTotais(c.filtro, c.periodo).map { c to it } },
                combine(cadastros.observarContas(), cadastros.observarCategorias(), cadastros.observarGrupos(), ::Triple),
                controlePeriodo.estado,
                confirmando,
            ) { (c, totais), (contas, categorias, grupos), ep, conf ->
                ListaUiState(
                    carregando = false,
                    semContas = contas.none { !it.arquivada },
                    confirmandoExclusao = conf,
                    periodo = ep.periodo,
                    anos = ep.anos,
                    filtro = c.filtro,
                    ordenacao = c.ordenacao,
                    totais = totais,
                    contas = contas,
                    categorias = categorias,
                    grupos = grupos,
                )
            }.catch { e ->
                Timber.w(e, "Falha ao carregar lançamentos")
                emit(ListaUiState(carregando = false, erro = true))
            }

        fun tentarNovamente() {
            tentativa.value++
        }

        /** Altera o filtro (busca e painel de filtros). */
        fun filtrar(transformacao: (FiltroLancamentos) -> FiltroLancamentos) {
            criterios.update { (f, o) -> transformacao(f) to o }
        }

        /** "Limpar filtros": volta tudo ao padrão, mantendo o período global (US3-5). */
        fun limparFiltros() {
            criterios.update { (_, o) -> FiltroLancamentos.VAZIO to o }
        }

        /** Ordena pelo campo; repetir o mesmo campo inverte o sentido (US3-4). */
        fun ordenarPor(campo: CampoOrdenacao) {
            criterios.update { (f, o) -> f to o.alternar(campo) }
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

        /** Nome sugerido para o arquivo exportado (contracts/file-formats.md). */
        fun nomeSugerido(formato: FormatoExportacao): String = ExportacaoRepository.nomeSugerido(formato, agora.dataHora())

        /** Exporta a lista atual para o documento [uri] criado pelo usuário ("Salvar em arquivo"). */
        fun exportarPara(
            formato: FormatoExportacao,
            uri: String,
        ) {
            viewModelScope.launch {
                exportando {
                    val linhas = arquivos.abrirSaida(uri).use { saida -> exportar(formato, saida) }
                    _eventos.send(EventoLista.Exportado(linhas))
                }
            }
        }

        /** Exporta a lista atual para um arquivo temporário e pede o compartilhamento do Android. */
        fun compartilhar(formato: FormatoExportacao) {
            viewModelScope.launch {
                exportando {
                    val arquivo = arquivos.novoArquivoParaCompartilhar(nomeSugerido(formato))
                    withContext(Dispatchers.IO) { arquivo.outputStream().use { exportar(formato, it) } }
                    _eventos.send(EventoLista.Compartilhar(arquivos.uriParaCompartilhar(arquivo), formato.tipoMime))
                }
            }
        }

        private suspend fun exportar(
            formato: FormatoExportacao,
            saida: OutputStream,
        ): Int {
            val (filtro, ordenacao) = criterios.value
            val periodo = controlePeriodo.estado.first().periodo
            return exportacao.exportar(formato, filtro, periodo, ordenacao, saida)
        }

        private suspend fun exportando(bloco: suspend () -> Unit) {
            try {
                bloco()
            } catch (e: IOException) {
                Timber.w(e, "Falha ao exportar")
                _eventos.send(EventoLista.FalhaExportacao)
            }
        }

        companion object {
            private const val STOP_TIMEOUT_MS = 5_000L

            /** Insere um cabeçalho antes do primeiro lançamento de cada dia. */
            fun comCabecalhos(itens: PagingData<LinhaLista>): PagingData<LinhaLista> =
                itens.insertSeparators { antes, depois ->
                    val dDepois = (depois as? LinhaLista.Item)?.item?.data ?: return@insertSeparators null
                    val dAntes = (antes as? LinhaLista.Item)?.item?.data
                    if (dAntes != dDepois) LinhaLista.Cabecalho(dDepois) else null
                }

            /**
             * Converte um lançamento em item de lista. Numa transferência, mostra origem → destino: no lado de
             * saída, a conta do lançamento é a origem; no lado de recebimento, é o destino.
             */
            fun paraItem(
                l: Lancamento,
                nomeConta: Map<Id, String>,
                nomeCategoria: Map<Id, String>,
                hoje: LocalDate,
            ): ItemLancamento {
                val conta = nomeConta[l.contaId].orEmpty()
                val categoria = nomeCategoria[l.categoriaId].orEmpty()
                val futuro = l.data > hoje
                if (l.ehTransferencia) {
                    val recebe = (l.transfEntrada + l.entrada).isPositive
                    val vinculada = nomeConta[l.contaVinculadaId].orEmpty()
                    val dePara = if (recebe) vinculada to conta else conta to vinculada
                    val valor = if (recebe) l.transfEntrada + l.entrada else l.transfSaida + l.saida
                    return ItemLancamento(l.id, l.data, l.descricao, categoria, valor, TipoItem.TRANSFERENCIA, futuro, dePara)
                }
                val (tipo, valor) =
                    when (l.tipo) {
                        TipoLancamento.MISTO -> TipoItem.MISTO to (l.entrada - l.saida)
                        TipoLancamento.ENTRADA -> TipoItem.ENTRADA to l.entrada
                        else -> TipoItem.SAIDA to l.saida
                    }
                return ItemLancamento(l.id, l.data, l.descricao, "$categoria • $conta", valor, tipo, futuro)
            }
        }
    }
