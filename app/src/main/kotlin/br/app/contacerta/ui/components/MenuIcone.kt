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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/** Botão com ícone que abre um menu de ações, com os cantos e as cores do app; escolher uma opção fecha o menu. */
@Composable
fun MenuIcone(
    icone: ImageVector,
    descricao: String,
    aberto: Boolean,
    onAberto: (Boolean) -> Unit,
    opcoes: List<OpcaoMenu>,
    modifier: Modifier = Modifier,
) {
    Box {
        BotaoIcone(icone, descricao, { onAberto(true) }, modifier)
        DropdownMenu(
            expanded = aberto,
            onDismissRequest = { onAberto(false) },
            shape = RoundedCornerShape(16.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            opcoes.forEach { opcao ->
                DropdownMenuItem(
                    text = { Text(opcao.texto) },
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
