package br.app.contacerta.data.backup

/** Resultado da restauração. */
data class ResultadoRestauracao(
    val lancamentosGravados: Int,
    val lancamentosIgnorados: Int,
)
