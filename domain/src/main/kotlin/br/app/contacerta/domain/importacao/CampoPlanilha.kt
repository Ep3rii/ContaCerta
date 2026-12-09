package br.app.contacerta.domain.importacao

/** Campos de um lançamento reconhecidos nas colunas da planilha (contracts/file-formats.md). */
enum class CampoPlanilha {
    DATA,
    DESCRICAO,
    CONTA,
    CATEGORIA,
    SUBCATEGORIA,
    ENTRADA,
    SAIDA,
    TRANSF_ENTRADA,
    TRANSF_SAIDA,
    CONTA_VINCULADA,
    GRUPO,

    /** Valor único com sinal (negativo = saída), quando a planilha não separa entrada e saída (spec 009). */
    VALOR,

    /** Sentido do [VALOR]: D/C, Débito/Crédito, Debit/Credit (spec 009). */
    TIPO,
}
