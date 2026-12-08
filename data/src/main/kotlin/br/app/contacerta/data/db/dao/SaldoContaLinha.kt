package br.app.contacerta.data.db.dao

/** Saldo atual de uma conta (regra S1), em centavos, já com o saldo inicial. */
data class SaldoContaLinha(
    val id: String,
    val saldo: Long,
)
