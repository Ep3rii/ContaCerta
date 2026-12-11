package br.app.contacerta.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.calc.Periodo

/**
 * Setas para o mês anterior e o seguinte e, no meio, o nome do mês, que abre a escolha de mês e ano. Fora do mês de
 * hoje ([noMesAtual] falso), aparece o atalho "Voltar para o mês atual". Usa a cor do conteúdo de quem o contém.
 */
@Composable
fun SeletorDeMes(
    mes: Periodo,
    anos: List<Int>,
    noMesAtual: Boolean,
    acoes: AcoesMes,
    modifier: Modifier = Modifier,
) {
    var escolhendo by rememberSaveable { mutableStateOf(false) }
    val cor = LocalContentColor.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { acoes.onMover(-1) }, modifier = Modifier.testTag(TagsMes.ANTERIOR)) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.mes_anterior), tint = cor)
        }
        Row(
            Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClickLabel = stringResource(R.string.mes_escolher)) { escolhendo = true }
                .testTag(TagsMes.ESCOLHER),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                nomeCurto(mes),
                style = MaterialTheme.typography.titleSmall,
                color = cor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = cor)
        }
        if (!noMesAtual) {
            TextButton(onClick = acoes.onMesAtual, modifier = Modifier.testTag(TagsMes.ATUAL)) {
                Text(stringResource(R.string.mes_voltar_atual), color = cor)
            }
        }
        IconButton(onClick = { acoes.onMover(1) }, modifier = Modifier.testTag(TagsMes.PROXIMO)) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.mes_proximo), tint = cor)
        }
    }
    if (escolhendo) {
        AlertDialog(
            onDismissRequest = { escolhendo = false },
            title = { Text(stringResource(R.string.mes_escolher)) },
            text = { SeletorPeriodoBar(mes, anos, acoes.onMes, acoes.onAno, empilhado = true) },
            confirmButton = { TextButton(onClick = { escolhendo = false }) { Text(stringResource(R.string.ok)) } },
        )
    }
}

/** "Novembro 2025", como no cabeçalho do Início. */
internal fun nomeCurto(mes: Periodo): String =
    if (mes.mes in
        1..Periodo.MESES.size
    ) {
        "${Periodo.MESES[mes.mes - 1]} ${mes.ano}"
    } else {
        mes.rotulo()
    }
