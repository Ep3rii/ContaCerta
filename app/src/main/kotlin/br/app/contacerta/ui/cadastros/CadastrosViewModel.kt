package br.app.contacerta.ui.cadastros

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Subcategoria
import br.app.contacerta.domain.model.TipoCategoria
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
import timber.log.Timber
import java.util.UUID
import javax.inject.Inject

/** Erro de um formulário de cadastro. */
enum class ErroCadastro { NOME_OBRIGATORIO, NOME_LONGO, NOME_DUPLICADO }

/** Formulário de categoria (FR-014). */
data class FormCategoria(
    val id: Id? = null,
    val nome: String = "",
    val tipo: TipoCategoria = TipoCategoria.DESPESA,
    val grupoPadraoId: Id? = null,
    val arquivada: Boolean = false,
    val ordem: Int = 0,
    val erro: ErroCadastro? = null,
)

/** Formulário de subcategoria (FR-014). */
data class FormSubcategoria(
    val id: Id? = null,
    val categoriaId: Id,
    val nome: String = "",
    val arquivada: Boolean = false,
    val erro: ErroCadastro? = null,
)

/** Formulário de grupo (FR-015). */
data class FormGrupo(
    val id: Id? = null,
    val nome: String = "",
    val faixa: FaixaRegra = FaixaRegra.NENHUMA,
    val arquivado: Boolean = false,
    val ordem: Int = 0,
    val erro: ErroCadastro? = null,
)

/** Exclusão em andamento e de que tipo de cadastro. */
data class ExclusaoCadastro(
    val tipo: TipoCadastro,
    val pedido: PedidoExclusao,
)

/** Estado das telas de categorias e grupos. */
data class CadastrosUiState(
    val categorias: List<Categoria> = emptyList(),
    val subcategorias: List<Subcategoria> = emptyList(),
    val grupos: List<Grupo> = emptyList(),
    val categoria: FormCategoria? = null,
    val subcategoria: FormSubcategoria? = null,
    val grupo: FormGrupo? = null,
    val excluindo: ExclusaoCadastro? = null,
    val erroGravacao: Boolean = false,
) {
    /** Subcategorias de cada categoria, em ordem alfabética. */
    val subcategoriasPorCategoria: Map<Id, List<Subcategoria>> get() = subcategorias.groupBy { it.categoriaId }
}

/** Gestão de categorias, subcategorias e grupos (US5-3, US5-4, FR-014 a FR-016). */
@HiltViewModel
class CadastrosViewModel
    @Inject
    constructor(
        private val cadastros: CadastroRepository,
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

        // Categorias

        fun novaCategoria() {
            edicao.update { it.copy(categoria = FormCategoria(ordem = estado.value.categorias.size)) }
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
            val c = Categoria(f.id ?: novoId(), f.nome.trim(), f.tipo, f.grupoPadraoId, f.arquivada, f.ordem)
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
            val s = Subcategoria(f.id ?: novoId(), f.categoriaId, f.nome.trim(), f.arquivada)
            gravar({ cadastros.salvarSubcategoria(s) }, aoDuplicar = { e ->
                e.copy(subcategoria = f.copy(erro = ErroCadastro.NOME_DUPLICADO))
            }) {
                it.copy(subcategoria = null)
            }
        }

        // Grupos

        fun novoGrupo() {
            edicao.update { it.copy(grupo = FormGrupo(ordem = estado.value.grupos.size)) }
        }

        fun editarGrupo(g: Grupo) {
            edicao.update { it.copy(grupo = FormGrupo(g.id, g.nome, g.faixa, g.arquivado, g.ordem)) }
        }

        fun alterarGrupo(t: (FormGrupo) -> FormGrupo) {
            edicao.update { e -> e.copy(grupo = e.grupo?.let { t(it).copy(erro = null) }) }
        }

        fun salvarGrupo() {
            val f = edicao.value.grupo ?: return
            val erro = validar(f.nome, Grupo.NOME_MAX)
            if (erro != null) return edicao.update { it.copy(grupo = f.copy(erro = erro)) }
            val g = Grupo(f.id ?: novoId(), f.nome.trim(), f.faixa, f.arquivado, f.ordem)
            gravar({ cadastros.salvarGrupo(g) }, aoDuplicar = { e -> e.copy(grupo = f.copy(erro = ErroCadastro.NOME_DUPLICADO)) }) {
                it.copy(grupo = null)
            }
        }

        /** Fecha qualquer formulário aberto. */
        fun fecharFormularios() {
            edicao.update { it.copy(categoria = null, subcategoria = null, grupo = null, erroGravacao = false) }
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
                edicao.update { it.copy(excluindo = ExclusaoCadastro(tipo, pedido), categoria = null, subcategoria = null, grupo = null) }
            }
        }

        fun cancelarExclusao() {
            edicao.update { it.copy(excluindo = null) }
        }

        fun excluir(destino: Id?) {
            val ex = edicao.value.excluindo ?: return
            gravar({ cadastros.excluir(ex.tipo, ex.pedido.id, destino) }) { it.copy(excluindo = null) }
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
                    TipoCadastro.GRUPO -> cadastros.salvarGrupo(e.grupos.first { it.id == ex.pedido.id }.copy(arquivado = true))
                    TipoCadastro.CONTA -> Unit
                }
            }) { it.copy(excluindo = null) }
        }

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
                    Timber.i(e, "Nome de cadastro duplicado")
                    edicao.update(aoDuplicar)
                } catch (e: CadastroEmUsoException) {
                    Timber.w(e, "Cadastro em uso sem destino")
                    edicao.update { it.copy(erroGravacao = true) }
                } catch (e: FalhaDeGravacaoException) {
                    Timber.w(e, "Falha ao gravar cadastro")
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
        TipoCadastro.GRUPO -> {
            val g = e.grupos.first { it.id == id }
            PedidoExclusao(id, g.nome, usos, e.grupos.filter { it.id != id && !it.arquivado }.map { it.id to it.nome })
        }
        TipoCadastro.CONTA -> error("Contas são excluídas na edição de conta")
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

private fun novoId() = UUID.randomUUID().toString()
