package br.app.contacerta.data.sync

/** Resultado de um ciclo de sincronização. */
sealed interface ResultadoSync {
    /** Ciclo completo: tudo enviado e recebido. */
    data object Sucesso : ResultadoSync

    /** Falhou; [codigo] é técnico (sem conteúdo do usuário) e vai para o `SyncLog`. */
    data class Falha(
        val codigo: String,
    ) : ResultadoSync
}
