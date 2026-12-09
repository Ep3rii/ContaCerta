package br.app.contacerta.data.db.dao

/** Total (centavos) de uma forma de transação; [id] nulo para os lançamentos sem forma. */
data class FormaLinha(
    val id: String?,
    val valor: Long,
)
