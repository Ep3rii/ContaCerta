package br.app.contacerta.ui.categorias

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.calc.ResultadoFaixa
import br.app.contacerta.domain.calc.ResultadoRegra
import br.app.contacerta.domain.format.PercentualBr
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.ui.cadastros.rotulo
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.components.cor
import br.app.contacerta.ui.theme.LocalCoresMarca

/** Fração da renda que enche as barras: a mesma nas três, com folga depois da maior meta. */
internal fun escalaBarras(regra: ResultadoRegra): Float {
    val maiorMeta = regra.faixas.maxOf { it.meta } / 100f * FOLGA_META
    val maiorGasto = regra.faixas.maxOf { it.realizado.cents.toFloat() / regra.receitas.cents }
    return maxOf(maiorMeta, maiorGasto)
}

@Composable
internal fun CartaoFaixa(
    f: ResultadoFaixa,
    regra: ResultadoRegra,
    escala: Float,
) {
    val nome = stringResource(f.faixa.rotulo())
    val percentual = PercentualBr.formatar(f.realizado, regra.receitas)
    val meta = stringResource(if (f.faixa == FaixaRegra.FUTURO) R.string.regra_meta_min else R.string.regra_meta_max, f.meta)
    val status = stringResource(if (f.dentroDaMeta) R.string.regra_dentro else R.string.regra_fora)
    val diferenca = valorTexto(regra.diferenca(f))
    val selo =
        when {
            f.dentroDaMeta -> status
            f.faixa == FaixaRegra.FUTURO -> stringResource(R.string.regra_faltam, diferenca)
            else -> stringResource(R.string.regra_acima, diferenca)
        }
    val descricao = stringResource(R.string.regra_faixa_desc, nome, valorTexto(f.realizado), percentual, meta, status)
    val fala = if (f.dentroDaMeta) descricao else "$descricao, $selo"
    Cartao(Modifier.fillMaxWidth().testTag(TagsCategorias.faixa(f.faixa)).clearAndSetSemantics { contentDescription = fala }) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.regra_faixa_titulo, nome, f.meta), style = MaterialTheme.typography.titleSmall)
                SeloFaixa(selo, aviso = !f.dentroDaMeta)
            }
            Text(
                stringResource(R.string.regra_valor_de_meta, valorTexto(f.realizado), valorTexto(regra.valorMeta(f)), percentual),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            BarraComMeta(f.realizado.cents.toFloat() / regra.receitas.cents / escala, f.meta / 100f / escala, f.faixa.cor())
        }
    }
}

@Composable
private fun SeloFaixa(
    texto: String,
    aviso: Boolean,
) {
    val marca = LocalCoresMarca.current
    val c = MaterialTheme.colorScheme
    Text(
        texto,
        style = MaterialTheme.typography.labelMedium,
        color = if (aviso) marca.avisoTexto else c.onPrimaryContainer,
        modifier =
            Modifier
                .background(if (aviso) marca.avisoFundo else c.primaryContainer, MaterialTheme.shapes.small)
                .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** Barra da faixa com um traço vertical na posição da meta. */
@Composable
private fun BarraComMeta(
    fracao: Float,
    meta: Float,
    cor: Color,
) {
    val trilho = MaterialTheme.colorScheme.surfaceContainerHighest
    val marca = MaterialTheme.colorScheme.onSurface
    val fundo = MaterialTheme.colorScheme.surfaceContainerLowest
    Canvas(Modifier.fillMaxWidth().height(16.dp)) {
        val altura = 8.dp.toPx()
        val topo = (size.height - altura) / 2
        val canto = CornerRadius(altura / 2)
        drawRoundRect(trilho, Offset(0f, topo), Size(size.width, altura), canto)
        drawRoundRect(cor, Offset(0f, topo), Size(size.width * fracao.coerceIn(0f, 1f), altura), canto)
        // O contorno na cor do cartão destaca o traço mesmo sobre uma barra escura.
        val x = size.width * meta.coerceIn(0f, 1f)
        drawRect(fundo, Offset(x - 3.dp.toPx(), topo), Size(6.dp.toPx(), altura))
        drawRect(marca, Offset(x - 1.dp.toPx(), 0f), Size(2.dp.toPx(), size.height))
    }
}

private const val FOLGA_META = 1.2f
