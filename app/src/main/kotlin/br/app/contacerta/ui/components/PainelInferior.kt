package br.app.contacerta.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable

/** Painel que sobe do rodapé, já aberto por inteiro. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PainelInferior(
    onFechar: () -> Unit,
    conteudo: @Composable () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onFechar, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) { conteudo() }
}
