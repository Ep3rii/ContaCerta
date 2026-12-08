package br.app.contacerta.data.sync

import java.io.IOException

/** O envio violou a unicidade por nome (HTTP 409 / `23505`): o app aplica a mescla por nome. */
class ConflitoUnicidadeException(
    mensagem: String = "Nome já existe na nuvem",
) : IOException(mensagem)
