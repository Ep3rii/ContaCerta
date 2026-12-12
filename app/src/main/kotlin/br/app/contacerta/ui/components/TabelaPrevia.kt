package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.format.DataBr
import br.app.contacerta.domain.importacao.ResultadoLinha

/**
 * Prévia das primeiras linhas com o ajuste escolhido (spec 017, E7): data, descrição e valor como vão entrar, ou por que
 * a linha ficaria de fora. A pessoa confere o resultado em vez de decifrar cada seletor.
 */
@Composable
fun TabelaPrevia(linhas: List<ResultadoLinha>) {
    if (linhas.isEmpty()) return
    Cartao(Modifier.fillMaxWidth().testTag(TAG_TABELA_PREVIA)) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            linhas.forEachIndexed { i, r ->
                if (i > 0) DivisorCartao()
                LinhaDaPrevia(r)
            }
        }
    }
}

@Composable
private fun LinhaDaPrevia(r: ResultadoLinha) {
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (r !is ResultadoLinha.Valida) {
            val motivo =
                when (r) {
                    ResultadoLinha.SemData -> R.string.previa_sem_data
                    ResultadoLinha.SemValor -> R.string.previa_sem_valor
                    else -> R.string.previa_valor_invalido
                }
            Text(stringResource(motivo), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            return@Row
        }
        val l = r.linha
        Column(Modifier.weight(1f)) {
            Text(l.descricao, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(DataBr.formatar(l.data), style = MaterialTheme.typography.bodySmall, color = suave)
        }
        val entrada = l.entrada + l.transfEntrada
        val saida = l.saida + l.transfSaida
        if (saida.isPositive) {
            ValorMonetario(saida, estilo = EstiloValor.SAIDA, prefixo = "−", umaLinha = true)
        } else {
            ValorMonetario(entrada, estilo = EstiloValor.ENTRADA, prefixo = "+", umaLinha = true)
        }
    }
}

/** Etiqueta da tabela de prévia, para os testes. */
const val TAG_TABELA_PREVIA = "importar_previa"
