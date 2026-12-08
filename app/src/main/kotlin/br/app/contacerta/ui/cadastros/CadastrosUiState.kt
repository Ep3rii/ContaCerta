package br.app.contacerta.ui.cadastros

import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Subcategoria

/** Estado da tela de categorias. */
data class CadastrosUiState(
    val categorias: List<Categoria> = emptyList(),
    val subcategorias: List<Subcategoria> = emptyList(),
    val grupos: List<Grupo> = emptyList(),
    val categoria: FormCategoria? = null,
    val subcategoria: FormSubcategoria? = null,
    val excluindo: ExclusaoCadastro? = null,
    val erroGravacao: Boolean = false,
) {
    /** Faixa da regra do grupo gravado numa categoria; `null` se a pessoa escolhe em cada transação. */
    fun faixa(grupoId: Id?): FaixaRegra? = grupos.firstOrNull { it.id == grupoId }?.faixa

    /** Subcategorias de cada categoria, em ordem alfabética. */
    val subcategoriasPorCategoria: Map<Id, List<Subcategoria>> get() = subcategorias.groupBy { it.categoriaId }
}
