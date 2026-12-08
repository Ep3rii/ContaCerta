package br.app.contacerta.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.calc.ModoPeriodo
import br.app.contacerta.domain.calc.Periodo
import kotlinx.datetime.LocalDate

/** Ações sobre o período global. */
data class AcoesPeriodo(
    val onMes: (Int) -> Unit = {},
    val onAno: (Int) -> Unit = {},
    val onModo: (ModoPeriodo) -> Unit = {},
    val onMover: (Int) -> Unit = {},
    val onDatas: (LocalDate, LocalDate) -> Unit = { _, _ -> },
)

/**
 * Título da tela com o período global (FR-006): setas para o período anterior e o próximo, modos Semana,
 * Mês, Ano, Tudo e Personalizado, e a escolha direta de mês e ano ao tocar no nome do período. Com [onVoltar], a seta
 * de voltar aparece antes do título.
 */
@Composable
fun CabecalhoPeriodo(
    titulo: String,
    periodo: Periodo,
    anos: List<Int>,
    acoes: AcoesPeriodo,
    onVoltar: (() -> Unit)? = null,
) {
    var escolhendo by rememberSaveable { mutableStateOf(false) }
    var escolhendoDatas by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            onVoltar?.let {
                IconButton(onClick = it) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.voltar))
                }
            }
            Column(
                Modifier
                    .weight(1f)
                    .clickable(role = Role.Button, onClickLabel = stringResource(R.string.periodo_escolher)) { escolhendo = true }
                    .heightIn(min = 48.dp)
                    .testTag(TagsPeriodo.ESCOLHER),
            ) {
                Text(titulo, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val cor = MaterialTheme.colorScheme.onSurfaceVariant
                    Text(
                        periodo.rotulo(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = cor,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = cor)
                }
            }
            val movel = periodo.modo != ModoPeriodo.TUDO
            IconButton(onClick = { acoes.onMover(-1) }, enabled = movel, modifier = Modifier.testTag(TagsPeriodo.ANTERIOR)) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.periodo_anterior))
            }
            IconButton(onClick = { acoes.onMover(1) }, enabled = movel, modifier = Modifier.testTag(TagsPeriodo.PROXIMO)) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.periodo_proximo))
            }
        }
        Modos(periodo.modo) { m -> if (m == ModoPeriodo.PERSONALIZADO) escolhendoDatas = true else acoes.onModo(m) }
    }
    if (escolhendoDatas) DialogoIntervalo(periodo.intervalo(), acoes.onDatas) { escolhendoDatas = false }
    if (escolhendo) {
        AlertDialog(
            onDismissRequest = { escolhendo = false },
            title = { Text(stringResource(R.string.periodo_escolher)) },
            text = { SeletorPeriodoBar(periodo, anos, acoes.onMes, acoes.onAno, empilhado = true) },
            confirmButton = {
                TextButton(onClick = {
                    escolhendo = false
                }, modifier = Modifier.testTag(TagsPeriodo.OK)) { Text(stringResource(R.string.ok)) }
            },
        )
    }
}

/** Uma pílula por modo; em telas estreitas ou com a fonte ampliada, a linha rola até a escolhida. */
@Composable
private fun Modos(
    atual: ModoPeriodo,
    onModo: (ModoPeriodo) -> Unit,
) {
    val rolagem = rememberScrollState()
    LaunchedEffect(atual, rolagem.maxValue) {
        if (rolagem.maxValue != Int.MAX_VALUE) rolagem.scrollTo(rolagem.maxValue * atual.ordinal / ModoPeriodo.entries.lastIndex)
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rolagem).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ModoPeriodo.entries.forEach { m ->
            Pilula(stringResource(m.rotulo()), atual == m, { onModo(m) }, Modifier.testTag(TagsPeriodo.modo(m)))
        }
    }
}

private fun ModoPeriodo.rotulo(): Int =
    when (this) {
        ModoPeriodo.SEMANA -> R.string.periodo_semana
        ModoPeriodo.MES -> R.string.periodo_mes
        ModoPeriodo.ANO -> R.string.periodo_ano
        ModoPeriodo.TUDO -> R.string.periodo_tudo
        ModoPeriodo.PERSONALIZADO -> R.string.periodo_personalizado
    }
