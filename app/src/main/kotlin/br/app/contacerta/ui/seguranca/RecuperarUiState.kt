package br.app.contacerta.ui.seguranca

import br.app.contacerta.data.db.dao.ExclusaoLinha

/** Estado da recuperação de lançamentos excluídos. */
data class RecuperarUiState(
    val carregando: Boolean = true,
    val exclusoes: List<ExclusaoLinha> = emptyList(),
    /** Quantos lançamentos voltaram na última escolha. */
    val recuperados: Int? = null,
)
