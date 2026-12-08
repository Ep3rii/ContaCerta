package br.app.contacerta.ui.inicio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.app.contacerta.R
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.ui.components.FONTE_AMPLIADA
import br.app.contacerta.ui.components.LinhaUnica
import br.app.contacerta.ui.theme.LocalCoresMarca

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

@Composable
private fun SeloNuvem(
    ligada: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.testTag(TagsInicio.NUVEM),
    ) {
        Row(
            Modifier.heightIn(min = 32.dp).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val cor = if (ligada) LocalCoresMarca.current.logoSinal else MaterialTheme.colorScheme.outline
            Box(Modifier.size(8.dp).background(cor, CircleShape))
            Text(
                stringResource(if (ligada) R.string.inicio_nuvem_ligada else R.string.inicio_so_aparelho),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
            )
        }
    }
}

/** Logo do ContaCerta: um "C" com o sinal de conferido. */
@Composable
private fun LogoContaCerta(modifier: Modifier) {
    val cores = LocalCoresMarca.current
    Canvas(modifier) {
        val u = size.width / LADO_LOGO

        fun ponto(
            x: Float,
            y: Float,
        ): Offset = Offset((x - MARGEM_LOGO) * u, (y - MARGEM_LOGO) * u)
        val traco = Stroke(13 * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawArc(cores.logoLetra, -58f, -244f, useCenter = false, topLeft = ponto(18f, 19f), size = Size(62 * u, 62 * u), style = traco)
        val sinal =
            Path().apply {
                ponto(47f, 50f).let { moveTo(it.x, it.y) }
                ponto(58f, 61f).let { lineTo(it.x, it.y) }
                ponto(84f, 35f).let { lineTo(it.x, it.y) }
            }
        drawPath(sinal, cores.logoSinal, style = traco)
    }
}

internal fun Saudacao.texto(): Int =
    when (this) {
        Saudacao.BOM_DIA -> R.string.inicio_bom_dia
        Saudacao.BOA_TARDE -> R.string.inicio_boa_tarde
        Saudacao.BOA_NOITE -> R.string.inicio_boa_noite
    }

// A logo foi desenhada numa área de 82 unidades, a partir de (9, 9).
private const val LADO_LOGO = 82f

private const val MARGEM_LOGO = 9f
