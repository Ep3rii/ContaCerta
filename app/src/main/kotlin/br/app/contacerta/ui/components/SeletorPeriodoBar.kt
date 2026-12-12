package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.calc.ModoPeriodo
import br.app.contacerta.domain.calc.Periodo

/** Identificadores do seletor de período para testes de UI. */
object TagsPeriodo {
    const val MES = "periodo_mes"
    const val ANO = "periodo_ano"
    const val ESCOLHER = "periodo_escolher"
    const val OK = "periodo_ok"
    const val DATAS_OK = "periodo_datas_ok"
    const val ANTERIOR = "periodo_anterior"
    const val PROXIMO = "periodo_proximo"
    const val DATAS_DE = "periodo_datas_de"
    const val DATAS_ATE = "periodo_datas_ate"

    fun modo(m: ModoPeriodo): String = "periodo_modo_${m.name}"

    /** Atalho do período personalizado (spec 020). */
    fun atalho(nome: String): String = "periodo_atalho_$nome"
}

/**
 * Seletor do período global (FR-006): mês (Todos, Janeiro…Dezembro) e ano (Todos, anos com dados).
 * Com uma
 * semana ou datas escolhidas, o mês fica em branco. [empilhado] serve a espaços estreitos.
 */
@Composable
fun SeletorPeriodoBar(
    periodo: Periodo,
    anos: List<Int>,
    onMes: (Int) -> Unit,
    onAno: (Int) -> Unit,
    modifier: Modifier = Modifier,
    empilhado: Boolean = false,
) {
    val todos = stringResource(R.string.periodo_todos)
    val opcoesMes = listOf(0 to todos) + Periodo.MESES.mapIndexed { i, m -> i + 1 to m }
    val listaAnos = (anos + listOfNotNull(periodo.ano.takeIf { it != 0 })).distinct().sortedDescending()
    val opcoesAno = listOf(0 to todos) + listaAnos.map { it to it.toString() }
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        val mes = @Composable { m: Modifier ->
            SeletorOpcoes<Int?>(
                stringResource(R.string.periodo_mes),
                opcoesMes,
                periodo.mes.takeIf {
                    periodo.inicio == null
                },
                { it?.let(onMes) },
                TagsPeriodo.MES,
                m,
            )
        }
        val ano = @Composable { m: Modifier ->
            SeletorOpcoes(stringResource(R.string.periodo_ano), opcoesAno, periodo.ano, onAno, TagsPeriodo.ANO, m)
        }
        if (empilhado) {
            mes(Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            ano(Modifier.fillMaxWidth())
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                mes(Modifier.weight(1f))
                ano(Modifier.weight(1f))
            }
        }
        Text(periodo.rotulo(), style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 4.dp))
    }
}
