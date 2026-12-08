package br.app.contacerta.ui.cadastros

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.data.log.RegistroDeEventos
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Subcategoria
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.model.novoIdAleatorio
import br.app.contacerta.domain.regra.GarantirGrupos
import br.app.contacerta.domain.repo.CadastroEmUsoException
import br.app.contacerta.domain.repo.CadastroRepository
import br.app.contacerta.domain.repo.FalhaDeGravacaoException
import br.app.contacerta.domain.repo.NomeDuplicadoException
import br.app.contacerta.domain.repo.TipoCadastro
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Gestão de categorias e subcategorias (US5-3, FR-014, FR-016; regra 50/30/20 da spec 005). */
@HiltViewModel
class CadastrosViewModel
    @Inject
    constructor(
        private val cadastros: CadastroRepository,
        private val garantirGrupos: GarantirGrupos,
    ) : ViewModel() {
        private val edicao = MutableStateFlow(CadastrosUiState())

        val estado: StateFlow<CadastrosUiState> =
            combine(cadastros.observarCategorias(), cadastros.observarSubcategorias(), cadastros.observarGrupos(), edicao) {
                cs,
                ss,
                gs,
                e,
                ->
                e.copy(categorias = cs, subcategorias = ss, grupos = gs)
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CadastrosUiState())

        init {
            viewModelScope.launch { garantirGrupos() }
        }

        // Categorias

        fun novaCategoria(tipo: TipoCategoria) {
            edicao.update { it.copy(categoria = FormCategoria(tipo = tipo, ordem = estado.value.categorias.size)) }
        }

        fun editarCategoria(c: Categoria) {
            edicao.update { it.copy(categoria = FormCategoria(c.id, c.nome, c.tipo, c.grupoPadraoId, c.arquivada, c.ordem)) }
        }

        fun alterarCategoria(t: (FormCategoria) -> FormCategoria) {
            edicao.update { e -> e.copy(categoria = e.categoria?.let { t(it).copy(erro = null) }) }
        }

        fun salvarCategoria() {
            val f = edicao.value.categoria ?: return
            val erro = validar(f.nome, Categoria.NOME_MAX)
            if (erro != null) return edicao.update { it.copy(categoria = f.copy(erro = erro)) }
            val c = Categoria(f.id ?: novoIdAleatorio(), f.nome.trim(), f.tipo, f.grupoPadraoId, f.arquivada, f.ordem)
            gravar({ cadastros.salvarCategoria(c) }, aoDuplicar = { e -> e.copy(categoria = f.copy(erro = ErroCadastro.NOME_DUPLICADO)) }) {
                it.copy(categoria = null)
            }
        }

        // Subcategorias

        fun novaSubcategoria(categoriaId: Id) {
            edicao.update { it.copy(subcategoria = FormSubcategoria(categoriaId = categoriaId)) }
        }

        fun editarSubcategoria(s: Subcategoria) {
            edicao.update { it.copy(subcategoria = FormSubcategoria(s.id, s.categoriaId, s.nome, s.arquivada)) }
        }

        fun alterarSubcategoria(t: (FormSubcategoria) -> FormSubcategoria) {
            edicao.update { e -> e.copy(subcategoria = e.subcategoria?.let { t(it).copy(erro = null) }) }
        }

        fun salvarSubcategoria() {
            val f = edicao.value.subcategoria ?: return
            val erro = validar(f.nome, Subcategoria.NOME_MAX)
            if (erro != null) return edicao.update { it.copy(subcategoria = f.copy(erro = erro)) }
            val s = Subcategoria(f.id ?: novoIdAleatorio(), f.categoriaId, f.nome.trim(), f.arquivada)
            gravar({ cadastros.salvarSubcategoria(s) }, aoDuplicar = { e ->
                e.copy(subcategoria = f.copy(erro = ErroCadastro.NOME_DUPLICADO))
            }) {
                it.copy(subcategoria = null)
            }
        }

        /** Volta da subcategoria para a página da categoria. */
        fun fecharSubcategoria() {
            edicao.update { it.copy(subcategoria = null) }
        }

        /** Fecha qualquer formulário aberto. */
        fun fecharFormularios() {
            edicao.update { it.copy(categoria = null, subcategoria = null, erroGravacao = false) }
        }

        // Exclusão com destino (FR-016)

        /** Conta os lançamentos do cadastro e oferece os destinos possíveis. */
        fun pedirExclusao(
            tipo: TipoCadastro,
            id: Id,
        ) {
            viewModelScope.launch {
                val usos = cadastros.contarUsos(tipo, id)
                val pedido = pedidoDeExclusao(estado.value, tipo, id, usos)
                edicao.update { it.copy(excluindo = ExclusaoCadastro(tipo, pedido), subcategoria = null) }
            }
        }

        fun cancelarExclusao() {
            edicao.update { it.copy(excluindo = null) }
        }

        fun excluir(destino: Id?) {
            val ex = edicao.value.excluindo ?: return
            gravar({ cadastros.excluir(ex.tipo, ex.pedido.id, destino) }) { depoisDeExcluir(it, ex) }
        }

        /** Arquivar no lugar de excluir (preserva o histórico). */
        fun arquivar() {
            val ex = edicao.value.excluindo ?: return
            val e = estado.value
            gravar({
                when (ex.tipo) {
                    TipoCadastro.CATEGORIA -> cadastros.salvarCategoria(e.categorias.first { it.id == ex.pedido.id }.copy(arquivada = true))
                    TipoCadastro.SUBCATEGORIA ->
                        cadastros.salvarSubcategoria(
                            e.subcategorias.first {
                                it.id == ex.pedido.id
                            }.copy(arquivada = true),
                        )
                    TipoCadastro.CONTA, TipoCadastro.GRUPO -> Unit
                }
            }) { depoisDeExcluir(it, ex) }
        }

        /** Sem a categoria, a página dela fecha; sem a subcategoria, a página da categoria continua aberta. */
        private fun depoisDeExcluir(
            e: CadastrosUiState,
            ex: ExclusaoCadastro,
        ): CadastrosUiState = e.copy(excluindo = null, categoria = e.categoria.takeIf { ex.tipo == TipoCadastro.SUBCATEGORIA })

        private fun gravar(
            bloco: suspend () -> Unit,
            aoDuplicar: (CadastrosUiState) -> CadastrosUiState = { it },
            depois: (CadastrosUiState) -> CadastrosUiState,
        ) {
            viewModelScope.launch {
                try {
                    bloco()
                    edicao.update { depois(it).copy(erroGravacao = false) }
                } catch (e: NomeDuplicadoException) {
                    RegistroDeEventos.informacao("nome_cadastro_duplicado", e)
                    edicao.update(aoDuplicar)
                } catch (e: CadastroEmUsoException) {
                    RegistroDeEventos.aviso("cadastro_uso_sem_destino", e)
                    edicao.update { it.copy(erroGravacao = true) }
                } catch (e: FalhaDeGravacaoException) {
                    RegistroDeEventos.aviso("falha_gravar_cadastro", e)
                    edicao.update { it.copy(erroGravacao = true) }
                }
            }
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }

/** Pedido de exclusão com os destinos possíveis (outros cadastros ativos do mesmo tipo). */
private fun pedidoDeExclusao(
    e: CadastrosUiState,
    tipo: TipoCadastro,
    id: Id,
    usos: Int,
): PedidoExclusao =
    when (tipo) {
        TipoCadastro.CATEGORIA -> {
            val c = e.categorias.first { it.id == id }
            PedidoExclusao(id, c.nome, usos, e.categorias.filter { it.id != id && !it.arquivada }.map { it.id to it.nome })
        }
        TipoCadastro.SUBCATEGORIA -> {
            val s = e.subcategorias.first { it.id == id }
            val irmas = e.subcategorias.filter { it.categoriaId == s.categoriaId && it.id != id && !it.arquivada }
            PedidoExclusao(id, s.nome, usos, irmas.map { it.id to it.nome }, destinoOpcional = true)
        }
        TipoCadastro.CONTA, TipoCadastro.GRUPO -> error("Tipo $tipo não é tratado aqui: esperado CATEGORIA ou SUBCATEGORIA")
    }

private fun validar(
    nome: String,
    max: Int,
): ErroCadastro? =
    when {
        nome.isBlank() -> ErroCadastro.NOME_OBRIGATORIO
        nome.trim().length > max -> ErroCadastro.NOME_LONGO
        else -> null
    }
