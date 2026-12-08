package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.Id

/** Classificação sugerida para um novo lançamento. */
data class Sugestao(
    val categoriaId: Id,
    val subcategoriaId: Id?,
    val grupoId: Id,
)
