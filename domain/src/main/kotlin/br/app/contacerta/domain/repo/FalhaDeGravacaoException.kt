package br.app.contacerta.domain.repo

/** Falha ao gravar no armazenamento local (ex.: armazenamento cheio). */
class FalhaDeGravacaoException(
    cause: Throwable,
) : RuntimeException("Não foi possível salvar no aparelho", cause)
