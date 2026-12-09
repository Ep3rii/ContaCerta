package br.app.contacerta.ui.contas

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Savings
import androidx.compose.ui.graphics.vector.ImageVector
import br.app.contacerta.R
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.domain.seed.ListaSugerida

/** Ícones de conta (data-model.md `Conta.icone`): chave gravada → ícone exibido. */
val ICONES_CONTA: Map<String, ImageVector> =
    linkedMapOf(
        "banco" to Icons.Filled.AccountBalance,
        "poupanca" to Icons.Filled.Savings,
        "investimento" to Icons.AutoMirrored.Filled.TrendingUp,
        "carteira" to Icons.Filled.AccountBalanceWallet,
        "cartao" to Icons.Filled.CreditCard,
    )

/** Nome falado de cada ícone (TalkBack). */
val ROTULOS_ICONE: Map<String, Int> =
    mapOf(
        "banco" to R.string.icone_banco,
        "poupanca" to R.string.icone_poupanca,
        "investimento" to R.string.icone_investimento,
        "carteira" to R.string.icone_carteira,
        "cartao" to R.string.icone_cartao,
    )

/** Ícone da chave [icone], ou o de banco para chaves desconhecidas (vindas de versões futuras). */
fun iconeDaConta(icone: String): ImageVector = ICONES_CONTA[icone] ?: Icons.Filled.AccountBalance

/** Paleta de cores das contas (a mesma da lista sugerida). */
val PALETA_CONTAS: List<Int> = (0 until TAMANHO_PALETA).map { ListaSugerida.cor(it) }

private const val TAMANHO_PALETA = 10

/** Nome exibido do tipo de conta. */
@StringRes
fun TipoConta.rotulo(): Int =
    when (this) {
        TipoConta.CORRENTE -> R.string.tipo_conta_corrente
        TipoConta.POUPANCA -> R.string.tipo_conta_poupanca
        TipoConta.INVESTIMENTO -> R.string.tipo_conta_investimento
        TipoConta.CARTEIRA -> R.string.tipo_conta_carteira
        TipoConta.CARTAO_OUTROS -> R.string.tipo_conta_cartao
        TipoConta.CARTAO_CREDITO -> R.string.tipo_conta_cartao_credito
    }
