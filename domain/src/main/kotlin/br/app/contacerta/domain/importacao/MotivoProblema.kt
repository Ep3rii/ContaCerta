package br.app.contacerta.domain.importacao

/** Por que uma linha ficou de fora da importação e aparece na revisão (spec 011). */
enum class MotivoProblema {
    /** Data ausente ou inválida (ex.: 31/02/2026). */
    DATA,

    /** Valor ilegível ou grande demais. */
    VALOR,
}
