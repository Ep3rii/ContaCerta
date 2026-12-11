package br.app.contacerta.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.app.contacerta.R
import br.app.contacerta.domain.model.Money
import br.app.contacerta.ui.cadastros.rotulo
import br.app.contacerta.ui.inicio.AcoesInicio
import br.app.contacerta.ui.inicio.InicioUiState
import br.app.contacerta.ui.theme.CoresEscuras
import br.app.contacerta.ui.theme.LocalCoresFinanceiras
import br.app.contacerta.ui.theme.LocalCoresMarca

/** Saldo total de hoje e, embaixo, o mês escolhido (com as setas) e as receitas e despesas dele. */
@Composable
internal fun CartaoSaldo(
    estado: InicioUiState,
    acoes: AcoesInicio,
    acoesMes: AcoesMes = AcoesMes(),
) {
    val marca = LocalCoresMarca.current
    // O cartão é escuro nos dois temas, então usa sempre os tons de valores do tema escuro.
    CompositionLocalProvider(LocalCoresFinanceiras provides CoresEscuras) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = marca.destaque,
            contentColor = marca.sobreDestaque,
            border = BorderStroke(1.dp, marca.bordaDestaque),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clickable(onClick = acoes.onContas)
                        .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 14.dp),
                ) {
                    TextoSuave(stringResource(R.string.inicio_saldo_total))
                    ValorMonetario(
                        estado.saldoTotal,
                        textStyle = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp),
                        umaLinha = true,
                    )
                    TextoSuave(pluralStringResource(R.plurals.inicio_contas, estado.contas, estado.contas) + " ›")
                }
                HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = Color.White.copy(alpha = 0.14f))
                SeletorDeMes(
                    estado.mesResumo,
                    estado.anos,
                    estado.noMesAtual,
                    acoesMes,
                    Modifier.padding(horizontal = 8.dp).padding(top = 4.dp),
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(onClick = acoes.onRelatorios)
                        .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ValorDoMes(R.string.vg_receitas, estado.receitas, EstiloValor.ENTRADA, "+", Modifier.weight(1f))
                    ValorDoMes(R.string.vg_despesas, estado.despesas, EstiloValor.SAIDA, "−", Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun TextoSuave(texto: String) {
    Text(texto, style = MaterialTheme.typography.bodySmall, color = LocalCoresMarca.current.sobreDestaqueSuave)
}

@Composable
private fun ValorDoMes(
    rotulo: Int,
    valor: Money,
    estilo: EstiloValor,
    sinal: String,
    modifier: Modifier,
) {
    Column(modifier) {
        TextoSuave(stringResource(R.string.inicio_no_mes, stringResource(rotulo)))
        ValorMonetario(
            valor,
            estilo = estilo,
            prefixo = if (valor.isZero) "" else sinal,
            textStyle = MaterialTheme.typography.titleMedium,
            umaLinha = true,
        )
    }
}
