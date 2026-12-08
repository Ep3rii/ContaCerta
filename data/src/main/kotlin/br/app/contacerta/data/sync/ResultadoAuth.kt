package br.app.contacerta.data.sync

/** Resultado de uma operação de login. */
sealed interface ResultadoAuth {
    /** Deu certo. */
    data object Ok : ResultadoAuth

    /** Falhou por [erro]. */
    data class Erro(
        val erro: ErroAuth,
    ) : ResultadoAuth
}
