package br.app.contacerta.domain.sync

/** O que fazer com um registro recebido no pull. */
enum class DecisaoPull {
    /** Não existe localmente: inserir. */
    INSERIR,

    /** Substituir o local pelo remoto e marcar como enviado (`dirty = false`). */
    SUBSTITUIR,

    /** O local tem uma alteração mais nova ainda não enviada: manter e reenviar. */
    MANTER_LOCAL,
}
