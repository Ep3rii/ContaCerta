package br.app.contacerta.ui.components

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.drop

/**
 * Estado de um campo de texto ligado a um valor que mora fora dele (no ViewModel). O campo é dono do que se digita, e
 * cada mudança vai para [onTexto]. Um [texto] que chega de fora só troca o campo quando é uma mudança de verdade (limpar,
 * restaurar o padrão, o filtro do ViewModel cortar o que foi digitado), e não quando é o eco atrasado de algo que o
 * próprio campo acabou de enviar: assim, digitar rápido não perde letras nem move o cursor.
 */
@Composable
internal fun rememberTextoSincronizado(
    texto: String,
    onTexto: (String) -> Unit,
): TextFieldState {
    val estado = rememberTextFieldState(texto)
    // O que o campo enviou e o ViewModel ainda não confirmou.
    val enviados = remember { mutableListOf<String>() }
    val avisar by rememberUpdatedState(onTexto)
    LaunchedEffect(texto) {
        val agora = estado.text.toString()
        if (agora != texto && texto !in enviados) estado.setTextAndPlaceCursorAtEnd(texto)
        if (agora == texto || texto !in enviados) enviados.clear()
    }
    LaunchedEffect(estado) {
        snapshotFlow { estado.text.toString() }.drop(1).collect { novo ->
            enviados += novo
            avisar(novo)
        }
    }
    return estado
}
