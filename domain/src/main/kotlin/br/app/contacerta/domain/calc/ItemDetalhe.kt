package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Money

/** Linha do detalhamento de uma categoria: subcategoria (ou "Sem subcategoria", com id nulo) e valor. */
data class ItemDetalhe(
    val subcategoriaId: Id?,
    val nome: String,
    val valor: Money,
)
