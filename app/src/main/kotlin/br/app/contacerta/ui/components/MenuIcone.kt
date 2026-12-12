package br.app.contacerta.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * Botão com ícone que abre um menu de ações, com os cantos e as cores do app; escolher uma opção fecha o menu. Com
 * [comTexto], o botão mostra a [descricao] ao lado do ícone (spec 018, A7). Opções de [OpcaoMenu.perigo] ficam em
 * vermelho (A8).
 */
@Composable
fun MenuIcone(
    icone: ImageVector,
    descricao: String,
    aberto: Boolean,
    onAberto: (Boolean) -> Unit,
    opcoes: List<OpcaoMenu>,
    modifier: Modifier = Modifier,
    comTexto: Boolean = false,
) {
    Box {
        val abrir = { onAberto(true) }
        if (comTexto) BotaoTextoIcone(icone, descricao, abrir, modifier) else BotaoIcone(icone, descricao, abrir, modifier)
        DropdownMenu(
            expanded = aberto,
            onDismissRequest = { onAberto(false) },
            shape = RoundedCornerShape(16.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            opcoes.forEach { opcao ->
                DropdownMenuItem(
                    text = { Text(opcao.texto, color = if (opcao.perigo) MaterialTheme.colorScheme.error else Color.Unspecified) },
                    onClick = {
                        onAberto(false)
                        opcao.onClick()
                    },
                    modifier = Modifier.testTag(opcao.tag),
                )
            }
        }
    }
}
