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
}
