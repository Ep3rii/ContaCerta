package br.app.contacerta.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import br.app.contacerta.R
import br.app.contacerta.domain.format.MoedaBr
import br.app.contacerta.domain.model.Money
import br.app.contacerta.ui.theme.LocalCoresFinanceiras

/** Como colorir um valor monetário. */
enum class EstiloValor { NEUTRO, ENTRADA, SAIDA, TRANSFERENCIA, SINAL }

/** `true` quando "Ocultar valores" está ativo (FR-034). Fornecido pela raiz do app. */
val LocalOcultarValores = compositionLocalOf { false }

/**
 * Valor em reais no formato pt-BR (FR-005). Com "Ocultar valores" ativo, mostra `R$ ••••` até um toque.
 * [EstiloValor.SINAL] usa verde para ≥ 0 e vermelho para < 0.
 */
@Composable
fun ValorMonetario(
    valor: Money,
    modifier: Modifier = Modifier,
    estilo: EstiloValor = EstiloValor.NEUTRO,
    prefixo: String = "",
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    umaLinha: Boolean = false,
) {
    val cores = LocalCoresFinanceiras.current
    val cor =
        when (estilo) {
            EstiloValor.NEUTRO -> LocalContentColor.current
            EstiloValor.ENTRADA -> cores.entrada
            EstiloValor.SAIDA -> cores.saida
            EstiloValor.TRANSFERENCIA -> cores.transferencia
            EstiloValor.SINAL -> if (valor.isNegative) cores.saida else cores.entrada
        }
    val ocultar = LocalOcultarValores.current
    var revelado by remember(ocultar) { mutableStateOf(false) }
    val texto = prefixo + MoedaBr.formatar(valor)
    if (ocultar && !revelado) {
        val descricao = stringResource(R.string.valor_oculto)
        Text(
            text = "R$ ••••",
            color = cor,
            style = textStyle,
            maxLines = if (umaLinha) 1 else Int.MAX_VALUE,
            modifier = modifier.clickable { revelado = true }.semantics { contentDescription = descricao },
        )
    } else {
        // umaLinha: o valor encolhe até caber (fonte ampliada — FR-037) em vez de quebrar no meio do número.
        Text(
            text = texto,
            color = cor,
            style = textStyle,
            maxLines = if (umaLinha) 1 else Int.MAX_VALUE,
            softWrap = !umaLinha,
            autoSize = if (umaLinha) TextAutoSize.StepBased(minFontSize = 6.sp, maxFontSize = textStyle.fontSize) else null,
            modifier = modifier,
        )
    }
}
