package br.app.contacerta.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.app.contacerta.domain.model.Money
import br.app.contacerta.ui.theme.CoresEscuras
import br.app.contacerta.ui.theme.LocalCoresFinanceiras
import br.app.contacerta.ui.theme.LocalCoresMarca

/** Cartão pequeno com um total do período; em destaque, usa as cores da marca. */
@Composable
internal fun CartaoTotal(
    titulo: String,
    valor: Money,
    estilo: EstiloValor,
    modifier: Modifier,
    destaque: Boolean = false,
) {
    val c = MaterialTheme.colorScheme
    val marca = LocalCoresMarca.current
    // O cartão em destaque é escuro nos dois temas, então usa sempre os tons de valores do tema escuro.
    CompositionLocalProvider(LocalCoresFinanceiras provides if (destaque) CoresEscuras else LocalCoresFinanceiras.current) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = if (destaque) marca.destaque else c.surfaceContainerLowest,
            border = BorderStroke(1.dp, if (destaque) marca.bordaDestaque else c.outlineVariant),
            modifier = modifier,
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val cor = if (destaque) marca.sobreDestaqueSuave else c.onSurfaceVariant
                LinhaUnica(titulo, MaterialTheme.typography.bodySmall.copy(color = cor))
                ValorMonetario(valor, estilo = estilo, textStyle = MaterialTheme.typography.titleMedium, umaLinha = true)
            }
        }
    }
}
