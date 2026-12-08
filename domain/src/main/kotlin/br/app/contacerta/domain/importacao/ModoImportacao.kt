package br.app.contacerta.domain.importacao

/** Modos de importação (FR-023). */
enum class ModoImportacao {
    /** Mantém os lançamentos atuais e ignora duplicados (regra I3). */
    ACRESCENTAR,

    /** Exclui todos os lançamentos atuais e grava os da planilha. Não pode ser desfeita (FR-023a). */
    SUBSTITUIR,
}
