package br.app.contacerta.domain.lancamento

/** Erros mostrados no próprio campo (FR-002). */
enum class ErroCampo {
    OBRIGATORIO,
    TEXTO_LONGO,
    VALOR_ZERO,
    VALOR_INVALIDO,
    VALOR_ACIMA_LIMITE,
    CONTA_ARQUIVADA,
    MESMA_CONTA,
    SUBCATEGORIA_INVALIDA,
    CATEGORIA_INCOMPATIVEL,
    REPETICAO_ANTIGA,
    PARCELAS_INVALIDAS,
    PRAZO_INVALIDO,
}
