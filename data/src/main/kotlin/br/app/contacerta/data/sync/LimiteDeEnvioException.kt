package br.app.contacerta.data.sync

import java.io.IOException

/** O servidor recusou novos envios de código por enquanto. */
class LimiteDeEnvioException : IOException("Limite de envios atingido")
