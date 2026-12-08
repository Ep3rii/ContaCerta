package br.app.contacerta.domain.filter

/** Ordenação da lista; o padrão é data mais recente primeiro (US3-4). */
data class Ordenacao(
    val campo: CampoOrdenacao,
    val crescente: Boolean,
) {
    /** Escolher o mesmo campo inverte o sentido; escolher outro campo começa do maior para o menor. */
    fun alternar(novo: CampoOrdenacao): Ordenacao = if (novo == campo) copy(crescente = !crescente) else Ordenacao(novo, crescente = false)

    companion object {
        /** Data, mais recente primeiro. */
        val PADRAO = Ordenacao(CampoOrdenacao.DATA, crescente = false)
    }
}
