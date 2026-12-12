package br.app.contacerta.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.calc.FaturaParaPagar
import br.app.contacerta.domain.format.MoedaBr
import br.app.contacerta.ui.theme.LocalCoresMarca

/** Fatura que vence logo, no Início (spec 017, E3), com o atalho para pagar. */
@Composable
fun AvisoFatura(
    aviso: FaturaParaPagar,
    onPagar: () -> Unit,
) {
    val marca = LocalCoresMarca.current
    val quando =
        when {
            aviso.diasParaVencer < 0 -> stringResource(R.string.fatura_aviso_vencida)
            aviso.diasParaVencer == 0 -> stringResource(R.string.fatura_aviso_hoje)
            else -> pluralStringResource(R.plurals.fatura_aviso_dias, aviso.diasParaVencer, aviso.diasParaVencer)
        }
    Row(
        Modifier
            .fillMaxWidth()
            .background(marca.avisoFundo, MaterialTheme.shapes.medium)
            .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
            .testTag(TAG_AVISO_FATURA),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Icons.Filled.CreditCard, contentDescription = null, tint = marca.avisoTexto, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.fatura_aviso_titulo, aviso.cartao.nome, quando),
                style = MaterialTheme.typography.bodyMedium,
                color = marca.avisoTexto,
            )
            Text(MoedaBr.formatar(aviso.fatura.falta), style = MaterialTheme.typography.titleSmall, color = marca.avisoTexto)
        }
        TextButton(onClick = onPagar) { Text(stringResource(R.string.fatura_pagar), color = marca.avisoTexto) }
    }
}

/** Etiqueta do aviso de fatura, para os testes. */
const val TAG_AVISO_FATURA = "aviso_fatura"
