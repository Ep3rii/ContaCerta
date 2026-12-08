package br.app.contacerta.domain.importacao

/** Resultado da leitura de uma linha (regra I2). */
sealed interface ResultadoLinha {
    /** Linha aproveitada. */
    data class Valida(
        val linha: LinhaImportada,
    ) : ResultadoLinha

    /** Linha totalmente vazia: pulada sem contar no resumo (como no protótipo). */
    data object Vazia : ResultadoLinha

    /** Data ausente ou inválida (ex.: 31/02/2026). */
    data object SemData : ResultadoLinha

    /** Nenhum dos quatro valores preenchido (ou todos zero). */
    data object SemValor : ResultadoLinha

    /** Valor ilegível ou acima de R$ 999.999.999,99. */
    data object Invalida : ResultadoLinha
}
