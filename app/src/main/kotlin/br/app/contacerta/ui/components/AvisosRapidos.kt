package br.app.contacerta.ui.components

import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Mensagens rápidas no rodapé da tela, como "Lançamento salvo". */
@Composable
fun AvisosRapidos(
    avisos: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(avisos, modifier)
}
