package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.FormaTransacao
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.domain.model.TipoLancamento

/**
 * A compra no crédito é feita num cartão (spec 006, US3): com essa forma, a lista de contas mostra só os cartões de
 * crédito cadastrados. Sem nenhum cartão, vale qualquer conta, como antes.
 */
object ContaDaForma {
    /** Contas que o formulário oferece. */
    fun opcoes(
        form: FormularioLancamento,
        contas: List<Conta>,
    ): List<Conta> {
        val visiveis = contas.filter { !it.arquivada || it.id == form.contaId || it.id == form.contaDestinoId }
        val cartoes = visiveis.filter { it.tipo == TipoConta.CARTAO_CREDITO }
        return if (noCredito(form) && cartoes.isNotEmpty()) cartoes else visiveis
    }

    /** Troca a conta quando ela não combina com a forma: cartão na compra no crédito, outra conta fora dele. */
    fun ajustar(
        form: FormularioLancamento,
        contas: List<Conta>,
    ): FormularioLancamento {
        // Só a saída é compra no crédito: entrada e transferência voltam para Pix.
        if (form.tipo != TipoLancamento.SAIDA &&
            form.forma == FormaTransacao.CREDITO
        ) {
            return ajustar(form.comForma(FormaTransacao.PIX), contas)
        }
        val atual = contas.firstOrNull { it.id == form.contaId }
        val ehCartao = atual?.tipo == TipoConta.CARTAO_CREDITO
        val ativas = contas.filter { !it.arquivada }
        val nova =
            when {
                noCredito(form) && !ehCartao -> ativas.firstOrNull { it.tipo == TipoConta.CARTAO_CREDITO }
                !noCredito(form) && ehCartao && form.tipo == TipoLancamento.SAIDA ->
                    ativas.firstOrNull {
                        it.tipo !=
                            TipoConta.CARTAO_CREDITO
                    }
                else -> null
            }
        return nova?.let { form.copy(contaId = it.id) } ?: form
    }

    /** A conta [id] escolhida; numa saída, escolher um cartão de crédito é comprar no crédito: a forma passa a Crédito. */
    fun aoEscolherConta(
        form: FormularioLancamento,
        id: String,
        contas: List<Conta>,
    ): FormularioLancamento {
        val escolhida = form.copy(contaId = id)
        val ehCartao = contas.firstOrNull { it.id == id }?.tipo == TipoConta.CARTAO_CREDITO
        val virarCredito = ehCartao && form.tipo == TipoLancamento.SAIDA && form.forma != FormaTransacao.CREDITO
        return if (virarCredito) escolhida.comForma(FormaTransacao.CREDITO) else escolhida
    }

    private fun noCredito(form: FormularioLancamento): Boolean = form.forma == FormaTransacao.CREDITO && form.tipo == TipoLancamento.SAIDA
}
