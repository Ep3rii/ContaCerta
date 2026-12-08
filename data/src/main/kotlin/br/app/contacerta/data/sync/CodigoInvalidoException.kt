package br.app.contacerta.data.sync

import java.io.IOException

/** O código digitado está errado ou expirou (FR-028). */
class CodigoInvalidoException : IOException("Código inválido ou expirado")
