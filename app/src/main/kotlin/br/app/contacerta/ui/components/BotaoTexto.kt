package br.app.contacerta.ui.components

import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Ação secundária, só com texto. [perigo] usa a cor de erro, para excluir ou apagar. */
@Composable
fun BotaoTexto(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    ativo: Boolean = true,
    perigo: Boolean = false,
) {
    val cor = if (perigo) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    TextButton(onClick = onClick, enabled = ativo, colors = ButtonDefaults.textButtonColors(contentColor = cor), modifier = modifier) {
        Text(texto)
    }
}
