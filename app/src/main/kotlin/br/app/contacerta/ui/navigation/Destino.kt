package br.app.contacerta.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.ui.graphics.vector.ImageVector
import br.app.contacerta.R

/** Identificador do botão "Novo lançamento" para testes de UI. */
const val TAG_NOVO_LANCAMENTO = "fab_novo_lancamento"

/** Destinos da barra inferior (spec 003, FR-004). O botão + fica no centro. */
enum class Destino(
    val rota: String,
    @StringRes val rotulo: Int,
    val icone: ImageVector,
) {
    INICIO("inicio", R.string.nav_inicio, Icons.Filled.Home),
    RELATORIOS("visao_geral", R.string.nav_relatorios, Icons.Filled.BarChart),
    REGRA("categorias", R.string.nav_regra, Icons.Filled.PieChart),
    CONTAS("contas", R.string.nav_contas, Icons.Filled.AccountBalanceWallet),
    ;

    /** Identificador da aba para testes de UI. */
    val tag: String get() = "aba_$rota"
}
