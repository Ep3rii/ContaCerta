package br.app.contacerta.data.backup

/** Por que um arquivo não pode ser restaurado. */
enum class MotivoBackupInvalido {
    /** Não é um backup do ContaCerta (ZIP sem manifesto ou outro formato). */
    NAO_E_BACKUP,

    /** Gerado por uma versão mais nova do app. */
    VERSAO_NOVA,

    /** Conteúdo corrompido ou inconsistente (referências, valores, pares de transferência). */
    CONTEUDO_INVALIDO,
}
