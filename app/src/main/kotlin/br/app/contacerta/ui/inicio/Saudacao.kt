package br.app.contacerta.ui.inicio

/** Cumprimento conforme a hora do aparelho. */
enum class Saudacao {
    BOM_DIA,
    BOA_TARDE,
    BOA_NOITE,
    ;

    companion object {
        private const val MANHA = 5
        private const val TARDE = 12
        private const val NOITE = 18

        /** Cumprimento para a [hora] (0 a 23). */
        fun da(hora: Int): Saudacao =
            when (hora) {
                in MANHA until TARDE -> BOM_DIA
                in TARDE until NOITE -> BOA_TARDE
                else -> BOA_NOITE
            }
    }
}
