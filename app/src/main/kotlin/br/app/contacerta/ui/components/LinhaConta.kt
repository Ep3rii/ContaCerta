package br.app.contacerta.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.format.DataBr
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Money
import br.app.contacerta.ui.contas.ItemConta
import br.app.contacerta.ui.contas.TagsContas
import br.app.contacerta.ui.contas.iconeDaConta
import br.app.contacerta.ui.contas.rotulo

/** Conta com ícone, tipo, saldo e o lápis para editar. */
@Composable
internal fun LinhaConta(
    item: ItemConta,
    onAbrir: (Id) -> Unit,
    onEditar: (Id?) -> Unit,
) {
    val conta = item.conta
    // Com a fonte ampliada (FR-037), o saldo desce para baixo do nome.
    val saldoAbaixo = LocalDensity.current.fontScale > FONTE_AMPLIADA
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.contas_abrir, conta.nome)) { onAbrir(conta.id) }
            .testTag(TagsContas.card(conta.id))
            .heightIn(min = 60.dp)
            .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).background(Color(conta.cor), MaterialTheme.shapes.small), Alignment.Center) {
            Icon(iconeDaConta(conta.icone), contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(conta.nome, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val fatura = item.faturaAtual
            Text(
                when {
                    fatura == null -> stringResource(conta.tipo.rotulo())
                    fatura.total.isZero -> stringResource(R.string.contas_fatura_sem_compras)
                    else -> stringResource(R.string.contas_fatura_vence, DataBr.formatar(fatura.vencimento).take(5))
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (saldoAbaixo) Valor(item)
        }
        if (!saldoAbaixo) Valor(item)
        val descricaoEditar = stringResource(R.string.contas_editar, conta.nome)
        IconButton(
            onClick = { onEditar(conta.id) },
            modifier = Modifier.testTag(TagsContas.editar(conta.id)).semantics { contentDescription = descricaoEditar },
        ) {
            val cor = MaterialTheme.colorScheme.onSurfaceVariant
            Icon(Icons.Filled.Edit, contentDescription = null, tint = cor, modifier = Modifier.size(20.dp))
        }
    }
}

/** Saldo atual da conta; no cartão de crédito, o que falta pagar da fatura atual. */
@Composable
private fun Valor(item: ItemConta) {
    val fatura = item.faturaAtual
    if (fatura == null) {
        Saldo(item.saldo)
    } else {
        ValorMonetario(
            fatura.falta,
            estilo = if (fatura.falta.isPositive) EstiloValor.SAIDA else EstiloValor.NEUTRO,
            textStyle = MaterialTheme.typography.titleSmall,
            umaLinha = true,
        )
    }
}

/** Saldo atual (S1), em vermelho quando negativo. */
@Composable
private fun Saldo(valor: Money) {
    ValorMonetario(
        valor,
        estilo = if (valor.cents < 0) EstiloValor.SINAL else EstiloValor.NEUTRO,
        textStyle = MaterialTheme.typography.titleSmall,
        umaLinha = true,
    )
}
