package br.app.contacerta.data.sync

/** Resultado de "Excluir minha conta". */
enum class ResultadoExclusao {
    /** Conta e dados apagados na nuvem e no aparelho. */
    EXCLUIDA,

    /** Sem conexão: nada foi apagado. */
    SEM_REDE,

    /** Sessão expirada: entrar de novo antes de excluir. */
    SESSAO_EXPIRADA,

    /** O servidor falhou: nada foi apagado no aparelho; dá para tentar de novo. */
    FALHA,
}
