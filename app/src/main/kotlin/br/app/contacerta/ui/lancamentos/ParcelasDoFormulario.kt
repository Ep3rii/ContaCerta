package br.app.contacerta.ui.lancamentos

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.format.MoedaBr
import br.app.contacerta.domain.lancamento.CampoLancamento
import br.app.contacerta.domain.lancamento.Parcelamento
import br.app.contacerta.domain.lancamento.ValidacaoLancamento
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.components.LinhaTexto
import br.app.contacerta.ui.components.TextoApoio

/** Quantidade de parcelas de uma compra nova, com o valor de cada uma; numa parcela existente, qual é ela. */
@Composable
internal fun ParcelasDoFormulario(
    estado: FormUiState,
    onParcelas: (String) -> Unit,
) {
    val f = estado.form
    val parcela = f.parcela
    if (parcela != null) {
        TextoApoio(stringResource(R.string.parcela_de, parcela, f.parcelas ?: parcela), Modifier.fillMaxWidth())
        return
    }
    if (!f.criaParcelas) return
    Cartao(Modifier.fillMaxWidth()) {
        LinhaTexto(
            rotulo = stringResource(R.string.parcelas_quantidade),
            texto = f.parcelasTexto,
            onTextoChange = { t -> onParcelas(t.filter(Char::isDigit).take(2)) },
            erro = estado.erro(CampoLancamento.PARCELAS),
            modifier = Modifier.testTag(TagsFormulario.PARCELAS),
            teclado = KeyboardType.Number,
            exemplo = stringResource(R.string.exemplo_parcelas),
        )
    }
    val quantidade = Parcelamento.quantidade(f.parcelasTexto) ?: return
    val total = ValidacaoLancamento.valor(f.valorTexto) ?: return
    val valores = Parcelamento.dividir(total, quantidade)
    val texto =
        if (valores.first() == valores.last()) {
            stringResource(R.string.parcelas_previa_iguais, quantidade, MoedaBr.formatar(valores.first()))
        } else {
            stringResource(R.string.parcelas_previa, quantidade, MoedaBr.formatar(valores.first()), MoedaBr.formatar(valores.last()))
        }
    TextoApoio(texto, Modifier.fillMaxWidth().padding(horizontal = 4.dp))
}
