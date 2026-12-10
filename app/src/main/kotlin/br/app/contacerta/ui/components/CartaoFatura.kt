package br.app.contacerta.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.calc.Fatura
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.SituacaoFatura
import br.app.contacerta.domain.format.DataBr
import br.app.contacerta.ui.theme.Movimento
import kotlinx.datetime.number

/** Uma fatura: mês, situação, total, o que falta e, ao tocar em "Ver compras", as compras dela. */
@Composable
fun CartaoFatura(
    fatura: Fatura,
    modifier: Modifier = Modifier,
    acao: @Composable () -> Unit = {},
) {
    var aberta by rememberSaveable(fatura.fechamento.toString()) { mutableStateOf(false) }
    val v = fatura.vencimento
    Cartao(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.fatura_de, Periodo.MESES[v.month.number - 1].lowercase(), v.year),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Selo(
                    stringResource(fatura.situacao.rotulo()),
                    aviso = fatura.situacao == SituacaoFatura.FECHADA,
                    neutro = fatura.situacao == SituacaoFatura.FUTURA,
                )
            }
            TextoApoio(stringResource(R.string.fatura_datas, DataBr.formatar(fatura.fechamento), DataBr.formatar(v)))
            LinhaValor(stringResource(R.string.fatura_total), fatura.total, EstiloValor.NEUTRO)
            if (fatura.pago.isPositive) LinhaValor(stringResource(R.string.fatura_pago), fatura.pago, EstiloValor.ENTRADA)
            if (fatura.situacao != SituacaoFatura.PAGA) LinhaValor(stringResource(R.string.fatura_falta), fatura.falta, EstiloValor.SAIDA)
            acao()
            if (fatura.compras.isNotEmpty()) {
                BotaoTexto(
                    pluralStringResource(
                        if (aberta) R.plurals.fatura_esconder else R.plurals.fatura_ver_compras,
                        fatura.compras.size,
                        fatura.compras.size,
                    ),
                    { aberta = !aberta },
                )
            }
            AnimatedVisibility(aberta, enter = expandVertically(Movimento.medio()), exit = shrinkVertically(Movimento.curto())) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    fatura.compras.forEach { c ->
                        val parcela = c.parcela?.let { " ($it/${c.parcelas})" }.orEmpty()
                        LinhaValor("${DataBr.formatar(c.data).take(5)} ${c.descricao}$parcela", c.saida - c.entrada, EstiloValor.NEUTRO)
                    }
                }
            }
        }
    }
}

private fun SituacaoFatura.rotulo(): Int =
    when (this) {
        SituacaoFatura.FUTURA -> R.string.fatura_futura
        SituacaoFatura.ABERTA -> R.string.fatura_aberta
        SituacaoFatura.FECHADA -> R.string.fatura_fechada
        SituacaoFatura.PAGA -> R.string.fatura_paga
    }
