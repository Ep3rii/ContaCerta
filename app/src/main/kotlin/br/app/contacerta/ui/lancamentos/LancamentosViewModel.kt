package br.app.contacerta.ui.lancamentos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
import br.app.contacerta.data.log.RegistroDeEventos
import br.app.contacerta.data.repo.ConsultaLancamentosRepository
import br.app.contacerta.data.repo.ExportacaoRepository
import br.app.contacerta.data.repo.FormatoExportacao
import br.app.contacerta.di.Hoje
import br.app.contacerta.domain.calc.ModoPeriodo
import br.app.contacerta.domain.filter.CampoOrdenacao
import br.app.contacerta.domain.filter.FiltroLancamentos
import br.app.contacerta.domain.filter.Ordenacao
import br.app.contacerta.domain.lancamento.EscopoParcela
import br.app.contacerta.domain.lancamento.ExcluirLancamento
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.domain.repo.CadastroRepository
import br.app.contacerta.domain.repo.FalhaDeGravacaoException
import br.app.contacerta.domain.repo.ResumoContasRepository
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
import java.io.IOException
import java.io.OutputStream
import javax.inject.Inject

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
        private val apoio: ApoioExportacao,
        private val navegacao: NavegacaoLista,
        private val resumos: ResumoContasRepository,
    ) : ViewModel() {
        private val confirmando = MutableStateFlow<ItemLancamento?>(null)
        private val criterios = MutableStateFlow(FiltroLancamentos.VAZIO to Ordenacao.PADRAO)
        private val tentativa = MutableStateFlow(0)

        /** Banco cujo extrato esta lista mostra, quando aberta pela aba Contas. */
        private var contaDoExtrato: Id? = null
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
                        val itens =
                            pagina.map {
                                LinhaLista.Item(paraItem(it, contas, categorias, dia, semConta = c.filtro.contaId != null)) as LinhaLista
                            }
                        if (c.ordenacao.campo == CampoOrdenacao.DATA) comCabecalhos(itens) else itens
                    }
                }.cachedIn(viewModelScope)

        init {
            // Card de conta tocado na aba Contas (US5-6): a lista abre filtrada só por aquela conta.
            viewModelScope.launch {
                navegacao.contaPendente.filterNotNull().collect { id ->
                    contaDoExtrato = id
                    criterios.update { (_, o) -> FiltroLancamentos(contaId = id) to o }
                    navegacao.atendido()
                }
            }
        }

        /** `true` quando a aba Mais pediu para abrir o menu "Exportar". */
        val exportacaoPendente: StateFlow<Boolean> = navegacao.exportacaoPendente

        /** O menu "Exportar" foi aberto pelo pedido da aba Mais. */
        fun exportacaoAtendida(): Unit = navegacao.exportacaoAtendida()

        val estado: StateFlow<ListaUiState> =
            tentativa
                .flatMapLatest { estadoDaTela() }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ListaUiState())

        private fun estadoDaTela(): Flow<ListaUiState> =
            combine(
                consultaAtual.flatMapLatest { c -> consulta.observarTotais(c.filtro, c.periodo).map { c to it } },
                combine(cadastros.observarContas(), cadastros.observarCategorias(), cadastros.observarGrupos(), ::Triple),
                combine(controlePeriodo.estado, resumos.observarSaldos(hoje.data()), ::Pair),
                confirmando,
            ) { (c, totais), (contas, categorias, grupos), (ep, saldos), conf ->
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
                    saldos = saldos,
                    categorias = categorias,
                    grupos = grupos,
                )
            }.catch { e ->
                RegistroDeEventos.aviso("falha_carregar_lancamentos", e)
                emit(ListaUiState(carregando = false, erro = true))
            }

        fun tentarNovamente() {
            tentativa.value++
        }

        /** Altera o filtro (busca e painel de filtros). */
        fun filtrar(transformacao: (FiltroLancamentos) -> FiltroLancamentos) {
            criterios.update { (f, o) -> transformacao(f) to o }
        }

        /** "Limpar filtros": volta tudo ao padrão, mantendo o período global (US3-5) e, no extrato, o banco. */
        fun limparFiltros() {
            criterios.update { (_, o) -> FiltroLancamentos(contaId = contaDoExtrato) to o }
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

        fun escolherModo(modo: ModoPeriodo) {
            viewModelScope.launch { controlePeriodo.escolherModo(modo) }
        }

        fun moverPeriodo(passos: Int) {
            viewModelScope.launch { controlePeriodo.mover(passos) }
        }

        fun escolherDatas(
            inicio: LocalDate,
            fim: LocalDate,
        ) {
            viewModelScope.launch { controlePeriodo.escolherDatas(inicio, fim) }
        }

        fun pedirExclusao(item: ItemLancamento) {
            confirmando.value = item
        }

        fun cancelarExclusao() {
            confirmando.value = null
        }

        fun confirmarExclusao(escopo: EscopoParcela = EscopoParcela.SO_ESTA) {
            val item = confirmando.value ?: return
            confirmando.value = null
            viewModelScope.launch {
                try {
                    val excluidos = excluirLancamento(item.id, escopo)
                    if (excluidos.isNotEmpty()) _eventos.send(EventoLista.Excluido(excluidos))
                } catch (e: FalhaDeGravacaoException) {
                    RegistroDeEventos.aviso("falha_excluir_lancamento", e)
                    _eventos.send(EventoLista.FalhaExclusao)
                }
            }
        }

        /** Nome sugerido para o arquivo exportado (contracts/file-formats.md). */
        fun nomeSugerido(formato: FormatoExportacao): String = ExportacaoRepository.nomeSugerido(formato, apoio.agora.dataHora())

        /** Exporta a lista atual para o documento [uri] criado pelo usuário ("Salvar em arquivo"). */
        fun exportarPara(
            formato: FormatoExportacao,
            uri: String,
        ) {
            viewModelScope.launch {
                exportando {
                    val linhas = apoio.arquivos.abrirSaida(uri).use { saida -> exportar(formato, saida) }
                    _eventos.send(EventoLista.Exportado(linhas))
                }
            }
        }

        /** Exporta a lista atual para um arquivo temporário e pede o compartilhamento do Android. */
        fun compartilhar(formato: FormatoExportacao) {
            viewModelScope.launch {
                exportando {
                    val arquivo = apoio.arquivos.novoArquivoParaCompartilhar(nomeSugerido(formato))
                    withContext(Dispatchers.IO) { arquivo.outputStream().use { exportar(formato, it) } }
                    _eventos.send(EventoLista.Compartilhar(apoio.arquivos.uriParaCompartilhar(arquivo), formato.tipoMime))
                }
            }
        }

        private suspend fun exportar(
            formato: FormatoExportacao,
            saida: OutputStream,
        ): Int {
            val (filtro, ordenacao) = criterios.value
            val periodo = controlePeriodo.estado.first().periodo
            return apoio.exportacao.exportar(formato, filtro, periodo, ordenacao, saida)
        }

        private suspend fun exportando(bloco: suspend () -> Unit) {
            try {
                bloco()
            } catch (e: IOException) {
                RegistroDeEventos.aviso("falha_exportar", e)
                _eventos.send(EventoLista.FalhaExportacao)
            }
        }

        companion object {
            private const val STOP_TIMEOUT_MS = 5_000L

            /**
             * Converte um lançamento em item de lista. Numa transferência, mostra origem → destino: no lado de
             * saída, a conta do lançamento é a origem; no lado de recebimento, é o destino. No extrato de um banco
             * ([semConta]), o nome do banco não se repete em cada linha.
             */
            fun paraItem(
                l: Lancamento,
                nomeConta: Map<Id, String>,
                nomeCategoria: Map<Id, String>,
                hoje: LocalDate,
                semConta: Boolean = false,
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
                val parcela = l.parcela?.let { "$it/${l.parcelas}" }
                val detalhe = listOfNotNull(parcela, categoria, conta.takeUnless { semConta }).joinToString(" • ")
                return ItemLancamento(l.id, l.data, l.descricao, detalhe, valor, tipo, futuro, parcela = parcela)
            }
        }
    }
