package br.app.contacerta.domain.repo

/** Já existe um cadastro ativo com o mesmo nome normalizado (FR-030a). */
class NomeDuplicadoException(
    val nome: String,
) : IllegalArgumentException("Já existe um cadastro chamado \"$nome\"")
