package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Ação secundária com contorno, na largura toda. */
@Composable
fun BotaoContorno(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    ativo: Boolean = true,
    detalhe: String? = null,
) {
    OutlinedButton(onClick = onClick, enabled = ativo, modifier = modifier.fillMaxWidth()) { TextoDoBotao(texto, detalhe) }
}
