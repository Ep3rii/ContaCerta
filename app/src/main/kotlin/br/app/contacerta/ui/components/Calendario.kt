package br.app.contacerta.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.calc.GradeDoMes
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.SelecaoDeDatas
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.number

private val INICIAIS = listOf("D", "S", "T", "Q", "Q", "S", "S")
private val ANOS = 2100 downTo 1950
private const val MESES_NO_ANO = 12

/**
 * Calendário do ContaCerta (spec 006, US6): mês com setas, toque no nome do mês para trocar o ano, e os dias de domingo a
 * sábado. Abre no mês da primeira data marcada ou no de [hoje].
 */
@Composable
internal fun Calendario(
    selecao: SelecaoDeDatas,
    hoje: LocalDate,
    onTocar: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val inicial = selecao.inicio ?: hoje
    var mes by rememberSaveable { mutableStateOf(inicial.year * MESES_NO_ANO + inicial.month.number - 1) }
    var escolhendoAno by rememberSaveable { mutableStateOf(false) }
    val visivel = YearMonth(mes / MESES_NO_ANO, mes % MESES_NO_ANO + 1)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).clickable(role = Role.Button) { escolhendoAno = true }.padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${Periodo.MESES[visivel.month.number - 1]} de ${visivel.year}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = stringResource(R.string.calendario_ano))
            }
            BotaoIcone(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.calendario_mes_anterior), { mes-- })
            BotaoIcone(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.calendario_mes_seguinte), { mes++ })
        }
        Row {
            INICIAIS.forEach {
                Text(
                    it,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        GradeDoMes.semanas(visivel).forEach { semana ->
            Row {
                semana.forEach { dia ->
                    val m = Modifier.weight(1f)
                    if (dia == null) {
                        Box(m.aspectRatio(1f))
                    } else {
                        DiaDoCalendario(dia, selecao.marcado(dia), selecao.noMeio(dia), dia == hoje, { onTocar(dia) }, m)
                    }
                }
            }
        }
    }
    if (escolhendoAno) {
        PainelEscolha(
            stringResource(R.string.calendario_ano),
            ANOS.map { it to "$it" },
            visivel.year,
            { mes = it * MESES_NO_ANO + visivel.month.number - 1 },
            { escolhendoAno = false },
            "calendario_ano",
        )
    }
}
