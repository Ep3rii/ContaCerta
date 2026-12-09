package br.app.contacerta.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Money
import br.app.contacerta.ui.cadastros.nome
import br.app.contacerta.ui.theme.CoresEscuras
import br.app.contacerta.ui.theme.LocalCoresMarca

/**
 * Quanto falta para a meta do Futuro. Leva a uma transferência: guardar em Poupança ou Investimento conta como Futuro
 * (spec 005, US2).
 */
@Composable
fun CartaoFuturo(
    falta: Money,
    onGuardar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val marca = LocalCoresMarca.current
    Surface(
        onClick = onGuardar,
        shape = MaterialTheme.shapes.large,
        color = marca.destaque,
        contentColor = marca.sobreDestaque,
        border = BorderStroke(1.dp, marca.bordaDestaque),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Filled.Savings, contentDescription = null, tint = CoresEscuras.entrada)
            Column {
                Text(stringResource(R.string.regra_guardar, valorTexto(falta)), style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(R.string.regra_guardar_como, FaixaRegra.FUTURO.nome()),
                    style = MaterialTheme.typography.bodySmall,
                    color = marca.sobreDestaqueSuave,
                )
            }
        }
    }
}
