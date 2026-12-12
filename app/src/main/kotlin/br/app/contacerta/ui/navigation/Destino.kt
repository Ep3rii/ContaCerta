package br.app.contacerta.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.ui.graphics.vector.ImageVector
import br.app.contacerta.R

/** Identificador do botão "Novo lançamento" para testes de UI. */
const val TAG_NOVO_LANCAMENTO = "fab_novo_lancamento"

/**
 * Destinos da barra inferior (spec 003, FR-004). O botão + fica no centro. Desde a spec 019, a lista de lançamentos
 * tem aba própria e a regra 50/30/20 fica dentro de Relatórios.
 */
enum class Destino(
    val rota: String,
    @StringRes val rotulo: Int,
    val icone: ImageVector,
) {
    INICIO("inicio", R.string.nav_inicio, Icons.Filled.Home),
    LANCAMENTOS("lancamentos", R.string.nav_lancamentos, Icons.AutoMirrored.Filled.ReceiptLong),
    RELATORIOS("visao_geral", R.string.nav_relatorios, Icons.Filled.BarChart),
    CONTAS("contas", R.string.nav_contas, Icons.Filled.AccountBalanceWallet),
    ;

    /** Identificador da aba para testes de UI. */
    val tag: String get() = "aba_$rota"
}
