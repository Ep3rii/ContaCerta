package br.app.contacerta.ui.cadastros

import br.app.contacerta.domain.repo.TipoCadastro

/** Exclusão em andamento e de que tipo de cadastro. */
data class ExclusaoCadastro(
    val tipo: TipoCadastro,
    val pedido: PedidoExclusao,
)
