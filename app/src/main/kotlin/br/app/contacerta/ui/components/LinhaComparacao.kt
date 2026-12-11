package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.format.MoedaBr
import br.app.contacerta.domain.relatorio.Variacao
import br.app.contacerta.ui.theme.LocalCoresFinanceiras
import kotlin.math.abs

/**
 * Um total do período e quanto ele mudou em relação ao anterior (spec 014, US3). [subirEhBom] diz se subir é boa
 * notícia (receitas, saldo) ou não (despesas), para a cor da variação.
 */
@Composable
fun LinhaComparacao(
    rotulo: String,
    variacao: Variacao,
    estilo: EstiloValor,
    subirEhBom: Boolean,
) {
    val percentual = variacao.percentual
    val cores = LocalCoresFinanceiras.current
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp).semantics(mergeDescendants = true) {}) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(rotulo, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            ValorMonetario(variacao.atual, estilo = estilo, textStyle = MaterialTheme.typography.titleSmall, umaLinha = true)
        }
        val anterior = variacao.anterior ?: return@Column
        val texto =
            when {
                percentual == null -> stringResource(R.string.comparacao_sem_base, MoedaBr.formatar(anterior))
                percentual == 0 -> stringResource(R.string.comparacao_igual, MoedaBr.formatar(anterior))
                percentual > 0 -> stringResource(R.string.comparacao_subiu, percentual, MoedaBr.formatar(anterior))
                else -> stringResource(R.string.comparacao_caiu, abs(percentual), MoedaBr.formatar(anterior))
            }
        val bom = percentual != null && percentual != 0 && (percentual > 0) == subirEhBom
        val ruim = percentual != null && percentual != 0 && !bom
        val cor =
            if (bom) {
                cores.entrada
            } else if (ruim) {
                cores.saida
            } else {
                suave
            }
        Text(texto, style = MaterialTheme.typography.bodySmall, color = cor)
    }
}
