package br.app.contacerta.domain.model

import br.app.contacerta.domain.filter.TextoNormalizado

/**
 * Conta bancária, carteira ou cartão (data-model.md › Conta).
 * `nome` tem de 1 a 60 caracteres; `saldoInicial` pode ser negativo.
 */
data class Conta(
    val id: Id,
    val nome: String,
    val tipo: TipoConta,
    val saldoInicial: Money = Money.ZERO,
    val cor: Int,
    val icone: String,
    val arquivada: Boolean = false,
    val ordem: Int = 0,
    /** Só no cartão de crédito: dias (1 a 31) em que a fatura fecha e vence (spec 006, US3). */
    val diaFechamento: Int? = null,
    val diaVencimento: Int? = null,
) {
    val nomeNorm: String get() = TextoNormalizado.normalizar(nome)

    companion object {
        const val NOME_MAX = 60

        /** Dias aceitos para o fechamento e o vencimento da fatura. */
        val DIAS_DA_FATURA = 1..31
    }
}
