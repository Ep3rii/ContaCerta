package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.model.Money

/** Topo da tela de faturas: quanto falta pagar ao todo e quando vence a próxima. */
@Composable
fun ResumoFaturas(
    aPagar: Money,
    proximoVencimento: String?,
) {
    Cartao(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            TextoApoio(stringResource(R.string.faturas_a_pagar))
            ValorMonetario(
                aPagar,
                estilo = if (aPagar.isPositive) EstiloValor.SAIDA else EstiloValor.NEUTRO,
                textStyle = MaterialTheme.typography.headlineSmall,
            )
            TextoApoio(
                proximoVencimento?.let { stringResource(R.string.faturas_proximo_vencimento, it) }
                    ?: stringResource(R.string.faturas_em_dia),
            )
        }
    }
}
