package br.app.contacerta.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

/** Barra inferior: duas abas de cada lado e o botão de novo lançamento no centro (spec 003). */
@Composable
fun BarraNavegacao(
    rotaAtual: String?,
    onNovo: () -> Unit,
    onDestino: (Destino) -> Unit,
) {
    val esquema = MaterialTheme.colorScheme
    Box {
        Surface(color = esquema.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.windowInsetsPadding(NavigationBarDefaults.windowInsets)) {
                HorizontalDivider()
                Row(Modifier.fillMaxWidth().selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
                    Destino.entries.forEachIndexed { i, d ->
                        if (i == Destino.entries.size / 2) Spacer(Modifier.weight(1f))
                        Aba(d, rotaAtual == d.rota, { onDestino(d) }, Modifier.weight(1f))
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = onNovo,
            shape = CircleShape,
            containerColor = esquema.primary,
            contentColor = esquema.onPrimary,
            modifier = Modifier.align(Alignment.TopCenter).offset(y = (-6).dp).testTag(TAG_NOVO_LANCAMENTO),
        ) { Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.novo_lancamento)) }
    }
}

@Composable
private fun Aba(
    destino: Destino,
    selecionada: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val cor = if (selecionada) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier
            .selectable(selected = selecionada, role = Role.Tab, onClick = onClick)
            .testTag(destino.tag)
            .heightIn(min = 72.dp)
            .padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) {
        Icon(destino.icone, contentDescription = null, tint = cor)
        // Com fonte ampliada (FR-037) o rótulo encolhe até caber, sem cortar no meio da palavra.
        Text(
            stringResource(destino.rotulo),
            color = cor,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            softWrap = false,
            // O mínimo também é multiplicado pela escala da fonte do sistema; 4sp cabe em 200%.
            autoSize = TextAutoSize.StepBased(minFontSize = 4.sp, maxFontSize = 11.sp),
        )
    }
}
