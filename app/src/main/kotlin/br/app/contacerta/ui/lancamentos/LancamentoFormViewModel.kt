package br.app.contacerta.ui.lancamentos

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.data.log.RegistroDeEventos
import br.app.contacerta.di.Hoje
import br.app.contacerta.domain.lancamento.CampoLancamento
import br.app.contacerta.domain.lancamento.CarregarFormulario
import br.app.contacerta.domain.lancamento.CategoriasCompativeis
import br.app.contacerta.domain.lancamento.ContaDaForma
import br.app.contacerta.domain.lancamento.ContextoCadastros
import br.app.contacerta.domain.lancamento.ErroCampo
import br.app.contacerta.domain.lancamento.EscopoParcela
import br.app.contacerta.domain.lancamento.FormularioLancamento
import br.app.contacerta.domain.lancamento.GerarRepeticoes
import br.app.contacerta.domain.lancamento.ResultadoSalvar
import br.app.contacerta.domain.lancamento.SalvarLancamento
import br.app.contacerta.domain.lancamento.SugestaoCategoria
import br.app.contacerta.domain.lancamento.TrocaDeTipo
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.FormaTransacao
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Modalidade
import br.app.contacerta.domain.model.Subcategoria
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.domain.regra.GarantirGrupos
import br.app.contacerta.domain.regra.GrupoInterno
import br.app.contacerta.domain.repo.CadastroRepository
import br.app.contacerta.domain.repo.LancamentoRepository
import br.app.contacerta.ui.navigation.RotaFormulario
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import javax.inject.Inject

/**
 * Formulário de novo lançamento, edição e duplicação (US1). Filtra categorias pelo tipo (FR-014a),
 * marca a regra da categoria (spec 005), sugere categoria pelo histórico (FR-004) e mantém o que foi
 * digitado se a gravação falhar (edge case "armazenamento cheio").
 */
@Suppress("TooManyFunctions") // Uma função por campo do formulário.
@HiltViewModel
class LancamentoFormViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val cadastros: CadastroRepository,
        private val lancamentos: LancamentoRepository,
        private val salvarLancamento: SalvarLancamento,
        private val carregarFormulario: CarregarFormulario,
        private val gerarRepeticoes: GerarRepeticoes,
        private val garantirGrupos: GarantirGrupos,
        private val hoje: Hoje,
    ) : ViewModel() {
        private val idEditado: Id? = savedStateHandle[RotaFormulario.ARG_ID]
        private val duplicarDe: Id? = savedStateHandle[RotaFormulario.ARG_DUPLICAR]

        // Tipo escolhido nas ações rápidas do Início.
        private val tipoInicial: TipoLancamento? =
            savedStateHandle.get<String>(RotaFormulario.ARG_TIPO)?.let { nome -> TipoLancamento.entries.firstOrNull { it.name == nome } }

        private val _estado = MutableStateFlow(FormUiState(editando = idEditado != null))
        val estado: StateFlow<FormUiState> = _estado.asStateFlow()

        private val _eventos = Channel<EventoForm>(Channel.BUFFERED)
        val eventos = _eventos.receiveAsFlow()

        private var todasContas: List<Conta> = emptyList()
        private var todasCategorias: List<Categoria> = emptyList()
        private var todasSubcategorias: List<Subcategoria> = emptyList()
        private var categoriaEscolhidaPeloUsuario = false
        private var regraEscolhidaPeloUsuario = false
        private var sugestaoJob: Job? = null

        init {
            viewModelScope.launch { iniciar() }
            viewModelScope.launch {
                combine(
                    cadastros.observarContas(),
                    cadastros.observarCategorias(),
                    cadastros.observarSubcategorias(),
                    cadastros.observarGrupos(),
                ) { c, cat, sub, g -> CadastrosDoFormulario(c, cat, sub, g) }
                    .collect { atualizarCadastros(it) }
            }
        }

        private suspend fun iniciar() {
            val origem = idEditado ?: duplicarDe
            val grupos = garantirGrupos()
            val form = if (origem != null) carregarExistente(origem) else novoFormulario()
            if (form == null) return
            val tipo = tipoInicial.takeIf { origem == null }
            // As categorias vêm antes do tipo: uma transferência já abre com a categoria padrão dela.
            if (tipo != null) todasCategorias = cadastros.observarCategorias().first()
            _estado.update { it.copy(carregando = false, form = form, grupos = grupos) }
            if (tipo != null) onTipo(tipo) else recalcularListas()
        }

        private suspend fun novoFormulario(): FormularioLancamento {
            val contas = cadastros.observarContas().first().filter { !it.arquivada }
            return FormularioLancamento(
                tipo = TipoLancamento.SAIDA,
                data = hoje.data(),
                contaId = contas.firstOrNull()?.id,
            ).comForma(lancamentos.ultimaForma() ?: FormaTransacao.PIX)
        }

        private suspend fun carregarExistente(origem: Id): FormularioLancamento? {
            val dataDuplicada = duplicarDe?.let { hoje.data() }
            val carregado = carregarFormulario(origem, duplicarCom = dataDuplicada)
            if (carregado == null) {
                val existe = lancamentos.obter(origem) != null
                val motivo = if (existe) Indisponivel.VARIOS_VALORES else Indisponivel.NAO_ENCONTRADO
                _estado.update { it.copy(carregando = false, indisponivel = motivo) }
                return null
            }
            categoriaEscolhidaPeloUsuario = true
            return carregado
        }

        private fun atualizarCadastros(c: CadastrosDoFormulario) {
            todasContas = c.contas
            todasCategorias = c.categorias
            todasSubcategorias = c.subcategorias
            _estado.update { it.copy(grupos = c.grupos) }
            recalcularListas()
        }

        private fun recalcularListas() {
            _estado.update { s ->
                val f = ContaDaForma.ajustar(s.form, todasContas)
                s.copy(
                    form = f,
                    contas = ContaDaForma.opcoes(f, todasContas),
                    categorias = CategoriasCompativeis.filtrar(f.tipo, todasCategorias),
                    subcategorias = todasSubcategorias.filter { it.categoriaId == f.categoriaId && !it.arquivada },
                )
            }
        }

        private fun editar(
            campo: CampoLancamento?,
            transformar: (FormularioLancamento) -> FormularioLancamento,
        ) {
            _estado.update { s ->
                val erros = campo?.let { s.erros - it } ?: s.erros
                s.copy(form = transformar(s.form), erros = erros, falhaGravacao = false)
            }
        }

        fun onTipo(tipo: TipoLancamento) {
            if (tipo != _estado.value.form.tipo) regraEscolhidaPeloUsuario = false
            editar(CampoLancamento.GRUPO) { f -> TrocaDeTipo.aplicar(f, tipo, todasCategorias, _estado.value.grupos) }
            _estado.update { it.copy(erros = it.erros - CampoLancamento.CATEGORIA - CampoLancamento.CONTA_DESTINO) }
            recalcularListas()
        }

        fun onData(data: LocalDate): Unit = editar(CampoLancamento.DATA) { it.copy(data = data) }

        fun onConta(id: Id) {
            editar(CampoLancamento.CONTA) { ContaDaForma.aoEscolherConta(it, id, todasContas) }
            recalcularListas()
        }

        fun onContaDestino(id: Id): Unit = editar(CampoLancamento.CONTA_DESTINO) { it.copy(contaDestinoId = id) }

        fun onValor(texto: String): Unit = editar(CampoLancamento.VALOR) { it.copy(valorTexto = texto) }

        fun onObservacao(texto: String): Unit = editar(CampoLancamento.OBSERVACAO) { it.copy(observacao = texto) }

        fun onRepetir(repetir: Boolean): Unit = editar(CampoLancamento.DATA) { it.copy(repetir = repetir) }

        fun onForma(forma: FormaTransacao) {
            editar(CampoLancamento.CONTA) { it.comForma(forma) }
            recalcularListas()
        }

        fun onModalidade(modalidade: Modalidade): Unit = editar(null) { it.comModalidade(modalidade).copy(repetir = false) }

        fun onParcelas(texto: String): Unit = editar(CampoLancamento.PARCELAS) { it.copy(parcelasTexto = texto) }

        fun cancelarEscopo(): Unit = _estado.update { it.copy(perguntandoEscopo = false) }

        /** Salva a parcela editada e as do [escopo]. */
        fun salvarParcelas(escopo: EscopoParcela) {
            _estado.update { it.copy(perguntandoEscopo = false) }
            salvar(escopo)
        }

        /** Faixa da regra 50/30/20 desta saída, que pode ser diferente da faixa da categoria. */
        fun onFaixa(faixa: FaixaRegra) {
            regraEscolhidaPeloUsuario = true
            editar(CampoLancamento.GRUPO) { it.copy(grupoId = GrupoInterno.escolher(faixa, it.grupoId, _estado.value.grupos)) }
        }

        fun onSubcategoria(id: Id?): Unit = editar(CampoLancamento.SUBCATEGORIA) { it.copy(subcategoriaId = id) }

        fun onCategoria(id: Id) {
            categoriaEscolhidaPeloUsuario = true
            sugestaoJob?.cancel()
            aplicarCategoria(id, subcategoriaId = null)
            _estado.update { it.copy(sugestaoAplicada = false) }
        }

        private fun aplicarCategoria(
            id: Id,
            subcategoriaId: Id?,
            grupoId: Id? = null,
        ) {
            val categoria = todasCategorias.firstOrNull { it.id == id }
            editar(CampoLancamento.CATEGORIA) { f ->
                // Sem regra na categoria, só vale a que a pessoa marcou: a da categoria anterior não serve.
                val marcado = f.grupoId.takeIf { regraEscolhidaPeloUsuario }
                val grupo = grupoId ?: TrocaDeTipo.grupo(f.tipo, categoria, _estado.value.grupos) ?: marcado
                f.copy(categoriaId = id, subcategoriaId = subcategoriaId, grupoId = grupo)
            }
            if (grupoId != null || categoria?.grupoPadraoId != null) regraEscolhidaPeloUsuario = false
            _estado.update { it.copy(erros = it.erros - CampoLancamento.GRUPO - CampoLancamento.SUBCATEGORIA) }
            recalcularListas()
        }

        /**
         * Sugestão pelo histórico (FR-004) com atraso curto: cada nova tecla cancela a consulta anterior, e a
         * sugestão só é aplicada se o usuário não escolheu uma categoria nem mudou o texto enquanto isso.
         */
        fun onDescricao(texto: String) {
            editar(CampoLancamento.DESCRICAO) { it.copy(descricao = texto) }
            sugestaoJob?.cancel()
            if (categoriaEscolhidaPeloUsuario || _estado.value.editando) return
            sugestaoJob =
                viewModelScope.launch {
                    delay(ATRASO_SUGESTAO_MS)
                    val tipoAtual = _estado.value.form.tipo
                    // Só do mesmo tipo: o grupo de uma entrada não serve para uma saída.
                    val historico = lancamentos.observarTodos().first().filter { it.tipo == tipoAtual }
                    val sugestao = SugestaoCategoria.sugerir(texto, historico)
                    if (sugestao == null || categoriaEscolhidaPeloUsuario) return@launch
                    if (_estado.value.form.let { it.descricao != texto || it.tipo != tipoAtual }) return@launch
                    val categoria = todasCategorias.firstOrNull { it.id == sugestao.categoriaId && !it.arquivada }
                    if (categoria == null || !CategoriasCompativeis.compativel(tipoAtual, categoria.tipo)) return@launch
                    aplicarCategoria(sugestao.categoriaId, sugestao.subcategoriaId, sugestao.grupoId)
                    _estado.update { it.copy(sugestaoAplicada = true) }
                }
        }

        fun salvar(): Unit = salvar(null)

        private fun salvar(escopo: EscopoParcela?) {
            if (_estado.value.salvando) return
            val form = _estado.value.form
            if (escopo == null && form.parcela != null) {
                _estado.update { it.copy(perguntandoEscopo = true) }
                return
            }
            // Cada mês passado ganha uma cópia: um ano digitado errado criaria centenas delas.
            if (form.repetir && form.data?.let { it < hoje.data().minus(1, DateTimeUnit.YEAR) } == true) {
                _estado.update { it.copy(erros = it.erros + (CampoLancamento.DATA to ErroCampo.REPETICAO_ANTIGA)) }
                return
            }
            _estado.update { it.copy(salvando = true, falhaGravacao = false) }
            viewModelScope.launch {
                val contexto = ContextoCadastros(todasContas, todasCategorias, todasSubcategorias)
                when (val r = salvarLancamento(_estado.value.form, contexto, idEditado, escopo ?: EscopoParcela.SO_ESTA)) {
                    ResultadoSalvar.Sucesso -> {
                        // Já está salvo: se a cópia dos meses passados falhar, o app tenta de novo na próxima abertura.
                        if (form.repetir) {
                            gerarRepeticoes(hoje.data())?.let {
                                RegistroDeEventos.aviso("falha_criar_repeticoes", it)
                            }
                        }
                        _estado.update { it.copy(salvando = false) }
                        _eventos.send(EventoForm.Salvo)
                    }
                    is ResultadoSalvar.Invalido -> _estado.update { it.copy(salvando = false, erros = r.erros) }
                    is ResultadoSalvar.FalhaGravacao -> _estado.update { it.copy(salvando = false, falhaGravacao = true) }
                }
            }
        }

        private companion object {
            const val ATRASO_SUGESTAO_MS = 300L
        }
    }
