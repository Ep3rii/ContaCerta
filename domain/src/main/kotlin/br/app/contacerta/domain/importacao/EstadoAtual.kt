package br.app.contacerta.domain.importacao

import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Subcategoria

/** Cadastros e chaves de duplicidade já gravados no aparelho, usados para montar o plano. */
data class EstadoAtual(
    val contas: List<Conta>,
    val grupos: List<Grupo>,
    val categorias: List<Categoria>,
    val subcategorias: List<Subcategoria>,
    /** Chaves `dedupe_key` (regra I3) dos lançamentos ativos. */
    val chaves: Set<String>,
)
