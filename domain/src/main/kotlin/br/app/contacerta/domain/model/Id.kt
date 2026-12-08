package br.app.contacerta.domain.model

import java.util.UUID
/** Identificador UUID gerado no aparelho (data-model.md › Convenções). */
typealias Id = String

/** Id aleatório para um registro novo. */
fun novoIdAleatorio(): Id = UUID.randomUUID().toString()
