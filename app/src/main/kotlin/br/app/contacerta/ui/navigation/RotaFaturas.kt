package br.app.contacerta.ui.navigation

/** Rota da tela de faturas de um cartão de crédito. */
object RotaFaturas {
    const val ARG_ID = "id"
    const val ROTA = "faturas/{$ARG_ID}"

    fun de(id: String): String = "faturas/$id"
}
