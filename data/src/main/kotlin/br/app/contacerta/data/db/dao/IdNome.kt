package br.app.contacerta.data.db.dao

/** Id e nome de um cadastro, para montar arquivos exportados sem carregar as entidades inteiras. */
data class IdNome(
    val id: String,
    val nome: String,
)
