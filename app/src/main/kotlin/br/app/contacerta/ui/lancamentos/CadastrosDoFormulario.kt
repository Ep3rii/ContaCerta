package br.app.contacerta.ui.lancamentos

import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Subcategoria

/** Cadastros que o formulário de lançamento acompanha. */
internal data class CadastrosDoFormulario(
    val contas: List<Conta>,
    val categorias: List<Categoria>,
    val subcategorias: List<Subcategoria>,
    val grupos: List<Grupo>,
)
