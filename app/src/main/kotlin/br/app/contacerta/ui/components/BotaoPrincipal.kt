package br.app.contacerta.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Ação principal da tela, na largura toda. */
@Composable
fun BotaoPrincipal(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    ativo: Boolean = true,
    detalhe: String? = null,
) {
    val interacao = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        enabled = ativo,
        shape = MaterialTheme.shapes.medium,
        interactionSource = interacao,
        modifier = modifier.escalaAoTocar(interacao).fillMaxWidth().heightIn(min = 52.dp),
    ) {
        TextoDoBotao(texto, detalhe)
    }
}
