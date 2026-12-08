package br.app.contacerta.ui.lancamentos

import br.app.contacerta.domain.lancamento.CampoLancamento
import br.app.contacerta.domain.lancamento.ErroCampo
import br.app.contacerta.domain.lancamento.FormularioLancamento
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Subcategoria
import kotlinx.datetime.minus

/** Estado imutável do formulário de lançamento (Princípio IV). */
data class FormUiState(
    val carregando: Boolean = true,
    val editando: Boolean = false,
    val form: FormularioLancamento = FormularioLancamento(),
    val erros: Map<CampoLancamento, ErroCampo> = emptyMap(),
    val contas: List<Conta> = emptyList(),
    val categorias: List<Categoria> = emptyList(),
    val subcategorias: List<Subcategoria> = emptyList(),
    val grupos: List<Grupo> = emptyList(),
    val sugestaoAplicada: Boolean = false,
    val salvando: Boolean = false,
    val falhaGravacao: Boolean = false,
    val indisponivel: Indisponivel? = null,
)
