package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.app.contacerta.R
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.ui.inicio.AcoesInicio
import br.app.contacerta.ui.inicio.InicioUiState
import br.app.contacerta.ui.inicio.Saudacao
import br.app.contacerta.ui.inicio.TagsInicio

/** Logo, saudação, mês, selo da nuvem e menu. */
@Composable
internal fun CabecalhoInicio(
    estado: InicioUiState,
    acoes: AcoesInicio,
) {
    // Com a fonte ampliada (FR-037), o selo da nuvem desce para a linha de baixo.
    val seloAbaixo = LocalDensity.current.fontScale > FONTE_AMPLIADA
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LogoContaCerta(Modifier.size(34.dp))
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                if (!estado.carregando) {
                    Text(
                        stringResource(estado.saudacao.texto()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LinhaUnica(
                        "${Periodo.MESES[estado.mes.mes - 1]} ${estado.mes.ano}",
                        MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                        Modifier.semantics { heading() },
                    )
                }
            }
            if (!seloAbaixo) SeloNuvem(estado.nuvemLigada, acoes.onNuvem)
            IconButton(onClick = acoes.onMenu, modifier = Modifier.testTag(TagsInicio.MENU)) {
                Icon(Icons.Filled.Menu, contentDescription = stringResource(R.string.inicio_menu))
            }
        }
        if (seloAbaixo) SeloNuvem(estado.nuvemLigada, acoes.onNuvem)
    }
}

internal fun Saudacao.texto(): Int =
    when (this) {
        Saudacao.BOM_DIA -> R.string.inicio_bom_dia
        Saudacao.BOA_TARDE -> R.string.inicio_boa_tarde
        Saudacao.BOA_NOITE -> R.string.inicio_boa_noite
    }
