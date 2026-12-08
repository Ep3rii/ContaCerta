package br.app.contacerta.seguranca

/** Estado do bloqueio do app. */
enum class EstadoBloqueio {
    /** Abertura do zero: lendo as preferências antes de mostrar qualquer dado. */
    VERIFICANDO,

    /** Exige autenticação. */
    BLOQUEADO,

    /** Liberado. */
    LIVRE,
}
