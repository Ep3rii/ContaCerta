package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.calc.Alerta
import br.app.contacerta.domain.format.PercentualBr
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.ui.cadastros.nome
import br.app.contacerta.ui.theme.LocalCoresMarca

/** Alertas da regra 50/30/20 no período (regra A1). */
@Composable
fun CartaoAlertas(
    alertas: List<Alerta>,
    modifier: Modifier = Modifier,
) {
    Cartao(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(R.string.alertas_titulo),
                style = MaterialTheme.typography.titleMedium,
                modifier =
                    Modifier.semantics {
                        heading()
                    },
            )
            alertas.forEach { a ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Cada tipo com o seu ícone e cor: bom em verde, aviso em âmbar, informação em cinza.
                    val (icone, cor) =
                        when (a) {
                            is Alerta.Sobrou -> Icons.Filled.CheckCircle to MaterialTheme.colorScheme.primary
                            is Alerta.GastouAMais, is Alerta.FuturoAbaixo, is Alerta.NecessidadesAcima ->
                                Icons.Filled.Warning to LocalCoresMarca.current.avisoTexto
                            else -> Icons.Filled.Info to MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    Icon(icone, contentDescription = null, tint = cor, modifier = Modifier.size(20.dp))
                    Text(textoAlerta(a), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

/** Texto de um alerta (regra A1), com os valores ocultos quando "Ocultar valores" estiver ligado. */
@Composable
private fun textoAlerta(a: Alerta): String =
    when (a) {
        is Alerta.GastouAMais -> stringResource(R.string.alerta_gastou_a_mais, valorTexto(a.diferenca))
        is Alerta.Sobrou -> stringResource(R.string.alerta_sobrou, valorTexto(a.valor))
        is Alerta.MaiorCategoria -> stringResource(R.string.alerta_maior_categoria, a.nome, PercentualBr.formatar(a.valor, a.totalDespesas))
        is Alerta.FuturoAbaixo ->
            stringResource(
                R.string.alerta_futuro_abaixo,
                FaixaRegra.FUTURO.nome(),
                PercentualBr.formatar(a.realizado, a.receitas),
                a.meta,
            )
        is Alerta.NecessidadesAcima ->
            stringResource(
                R.string.alerta_necessidades_acima,
                FaixaRegra.NECESSIDADES.nome(),
                PercentualBr.formatar(a.realizado, a.receitas),
                a.meta,
            )
        Alerta.Neutro -> stringResource(R.string.alerta_neutro)
    }
