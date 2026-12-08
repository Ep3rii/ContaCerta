package br.app.contacerta.ui.importar

/** Motivos de erro mostrados na tela de importação. */
enum class ErroImportacao {
    /** Arquivo ilegível ou de formato desconhecido (US4-8). */
    FORMATO,

    /** Nenhuma aba com as colunas Data e Descrição (US4-8). */
    SEM_ABAS,

    /** Falha ao gravar (ex.: armazenamento cheio); nada mudou. */
    GRAVACAO,
}
