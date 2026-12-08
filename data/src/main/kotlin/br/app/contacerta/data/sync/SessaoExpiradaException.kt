package br.app.contacerta.data.sync

import java.io.IOException

/** Sem sessão válida (HTTP 401): o uso local continua e a tela pede novo login. */
class SessaoExpiradaException : IOException("Sessão expirada")
