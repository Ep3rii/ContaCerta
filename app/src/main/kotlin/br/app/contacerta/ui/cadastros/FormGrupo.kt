package br.app.contacerta.ui.cadastros

import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Id

/** Formulário de grupo (FR-015). */
data class FormGrupo(
    val id: Id? = null,
    val nome: String = "",
    val faixa: FaixaRegra = FaixaRegra.NENHUMA,
    val arquivado: Boolean = false,
    val ordem: Int = 0,
    val erro: ErroCadastro? = null,
)
