package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Money

/** Total de despesas de uma categoria; `categoriaId` nulo representa "Outras" na rosca. */
data class TotalCategoria(
    val categoriaId: Id?,
    val nome: String,
    val valor: Money,
)
