package br.app.contacerta.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.ui.theme.LocalCoresFinanceiras

/** Entrada, Saída e Transferência do formulário, na mesma faixa segmentada dos períodos e das formas de transação. */
@Composable
internal fun SeletorTipoLancamento(
    atual: TipoLancamento,
    onTipo: (TipoLancamento) -> Unit,
) {
    FaixaSegmentada(
        listOf(TipoLancamento.ENTRADA, TipoLancamento.SAIDA, TipoLancamento.TRANSFERENCIA).map { it to stringResource(rotuloTipo(it)) },
        atual,
        onTipo,
        { "tipo_${it.name}" },
    )
}

@Composable
internal fun corTipo(tipo: TipoLancamento): Color {
    val cores = LocalCoresFinanceiras.current
    return when (tipo) {
        TipoLancamento.ENTRADA -> cores.entrada
        TipoLancamento.TRANSFERENCIA -> cores.transferencia
        else -> cores.saida
    }
}

private fun rotuloTipo(t: TipoLancamento) =
    when (t) {
        TipoLancamento.ENTRADA -> R.string.tipo_entrada
        TipoLancamento.TRANSFERENCIA -> R.string.tipo_transferencia
        else -> R.string.tipo_saida
    }
