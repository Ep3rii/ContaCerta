package br.app.contacerta.domain.model

/** Tipo da conta (data-model.md `Conta.tipo`). */
enum class TipoConta {
    CORRENTE,
    POUPANCA,
    INVESTIMENTO,
    CARTEIRA,
    CARTAO_OUTROS,

    /** Cartão de crédito com fatura: as compras só mudam o saldo quando a fatura é paga (spec 006). */
    CARTAO_CREDITO,
    ;

    /** Transferir para uma conta destas conta como Futuro na regra 50/30/20 (spec 005). */
    val guardaDinheiro: Boolean get() = this == POUPANCA || this == INVESTIMENTO
}
