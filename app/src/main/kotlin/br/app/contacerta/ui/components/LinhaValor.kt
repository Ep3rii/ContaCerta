package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import br.app.contacerta.domain.model.Money

/** Rótulo à esquerda e valor em reais à direita. */
@Composable
fun LinhaValor(
    rotulo: String,
    valor: Money,
    estilo: EstiloValor,
) {
    val texto = MaterialTheme.typography.bodyMedium
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(rotulo, style = texto, modifier = Modifier.weight(1f))
        ValorMonetario(valor, estilo = estilo, textStyle = texto, umaLinha = true)
    }
}
