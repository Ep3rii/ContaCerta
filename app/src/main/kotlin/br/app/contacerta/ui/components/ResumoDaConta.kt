package br.app.contacerta.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.app.contacerta.R
import br.app.contacerta.domain.filter.TotaisFiltro
import br.app.contacerta.domain.model.Money
import br.app.contacerta.ui.theme.CoresEscuras
import br.app.contacerta.ui.theme.LocalCoresFinanceiras
import br.app.contacerta.ui.theme.LocalCoresMarca

/**
 * Topo do extrato de um banco, no visual do cartão de saldo do Início: o saldo de hoje (no cartão de crédito, o que
 * está em aberto) e, embaixo, entradas, saídas e o resultado do período escolhido.
 */
@Composable
fun ResumoDaConta(
    saldo: Money,
    cartao: Boolean,
    t: TotaisFiltro,
) {
    val marca = LocalCoresMarca.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
        // O cartão é escuro nos dois temas, então usa sempre os tons de valores do tema escuro.
        CompositionLocalProvider(LocalCoresFinanceiras provides CoresEscuras) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = marca.destaque,
                contentColor = marca.sobreDestaque,
                border = BorderStroke(1.dp, marca.bordaDestaque),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column {
                        TextoSuave(stringResource(if (cartao) R.string.conta_em_aberto else R.string.conta_saldo_atual))
                        val emAberto = cartao && saldo.isNegative
                        ValorMonetario(
                            if (cartao) saldo.abs() else saldo,
                            estilo = if (emAberto) EstiloValor.SAIDA else EstiloValor.NEUTRO,
                            textStyle = MaterialTheme.typography.displaySmall.copy(fontSize = 30.sp),
                            umaLinha = true,
                        )
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                    TotaisDoExtrato(t)
                    TextoSuave(pluralStringResource(R.plurals.contas_lancamentos, t.quantidade, t.quantidade))
                }
            }
        }
    }
}

/** Entradas, saídas e resultado lado a lado; com a fonte ampliada, um embaixo do outro. */
@Composable
private fun TotaisDoExtrato(t: TotaisFiltro) {
    val resultado = stringResource(if (t.saldo.isNegative) R.string.vg_faltou else R.string.vg_sobrou)
    val itens =
        listOf(
            Triple(stringResource(R.string.conta_entradas), t.entradas, EstiloValor.ENTRADA),
            Triple(stringResource(R.string.conta_saidas), t.saidas, EstiloValor.SAIDA),
            Triple(resultado, t.saldo, EstiloValor.SINAL),
        )
    if (LocalDensity.current.fontScale > FONTE_EMPILHAR) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itens.forEach { (rotulo, valor, estilo) ->
                Row {
                    TextoSuave(rotulo, Modifier.weight(1f))
                    ValorMonetario(valor, estilo = estilo, textStyle = MaterialTheme.typography.titleSmall, umaLinha = true)
                }
            }
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            itens.forEach { (rotulo, valor, estilo) ->
                Column(Modifier.weight(1f)) {
                    TextoSuave(rotulo)
                    ValorMonetario(valor, estilo = estilo, textStyle = MaterialTheme.typography.titleSmall, umaLinha = true)
                }
            }
        }
    }
}

@Composable
private fun TextoSuave(
    texto: String,
    modifier: Modifier = Modifier,
) {
    LinhaUnica(texto, MaterialTheme.typography.bodySmall.copy(color = LocalCoresMarca.current.sobreDestaqueSuave), modifier)
}
