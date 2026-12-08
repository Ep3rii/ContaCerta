package br.app.contacerta.data.sync

import java.io.IOException

/** Erro do servidor com um código técnico (sem conteúdo do usuário), para o `SyncLog`. */
class FalhaRemotaException(
    val codigo: String,
    causa: Throwable? = null,
) : IOException("Falha remota: $codigo", causa)
