package br.app.contacerta.data.sync

/** Motivo de uma falha de login, para a mensagem da tela (nunca bloqueia o uso local — FR-028). */
enum class ErroAuth {
    EMAIL_INVALIDO,
    CODIGO_FORMATO,
    CODIGO_INVALIDO,
    AGUARDE_REENVIO,
    LIMITE_ENVIOS,
    SEM_REDE,
    INDISPONIVEL,
}
