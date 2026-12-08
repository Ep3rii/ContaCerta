package br.app.contacerta.domain.repo

/** Já existe um cadastro ativo com o mesmo nome normalizado (FR-030a). */
class NomeDuplicadoException(
    val nome: String,
) : IllegalArgumentException("Nome repetido (${nome.length} caracteres): esperado um nome único entre os cadastros ativos")
