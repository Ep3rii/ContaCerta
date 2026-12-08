package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/** Tela com a barra de título, o conteúdo e, se houver [avisos], as mensagens rápidas no rodapé. */
@Composable
fun TelaComTitulo(
    titulo: String,
    onVoltar: () -> Unit,
    avisos: SnackbarHostState? = null,
    acao: @Composable () -> Unit = {},
    conteudo: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        BarraTitulo(titulo, onVoltar, acao)
        Box(Modifier.weight(1f)) {
            conteudo()
            avisos?.let { SnackbarHost(it, Modifier.align(Alignment.BottomCenter)) }
        }
    }
}
