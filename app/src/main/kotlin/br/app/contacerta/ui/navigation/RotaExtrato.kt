package br.app.contacerta.ui.navigation

import br.app.contacerta.ui.lancamentos.LancamentosViewModel

/** Rota do extrato de um banco: a lista só com os lançamentos da conta, aberta pela aba Contas (spec 019). */
object RotaExtrato {
    const val ROTA = "extrato/{${LancamentosViewModel.ARG_CONTA}}"

    fun de(contaId: String): String = "extrato/$contaId"
}
