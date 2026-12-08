package br.app.contacerta.ui.cadastros

import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.TipoCategoria

/** Formulário de categoria (FR-014). */
data class FormCategoria(
    val id: Id? = null,
    val nome: String = "",
    val tipo: TipoCategoria = TipoCategoria.DESPESA,
    val grupoPadraoId: Id? = null,
    val arquivada: Boolean = false,
    val ordem: Int = 0,
    val erro: ErroCadastro? = null,
)
