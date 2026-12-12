package br.app.contacerta.ui.navigation

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Avisos rápidos do app, num escopo que sobrevive à troca de tela. Um aviso novo fecha o anterior, para o "Desfazer"
 * nunca esperar na fila atrás de outra mensagem.
 */
class Avisos(
    private val snackbar: SnackbarHostState,
    private val escopo: CoroutineScope,
) {
    /** Mostra [mensagem]. */
    fun mostrar(mensagem: String) {
        escopo.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(mensagem)
        }
    }

    /** Mostra [mensagem] com a ação [acao] por pelo menos 5 segundos (FR-003); [onAcao] roda se a pessoa tocar nela. */
    fun comAcao(
        mensagem: String,
        acao: String,
        onAcao: () -> Unit,
    ) {
        escopo.launch {
            snackbar.currentSnackbarData?.dismiss()
            val r = snackbar.showSnackbar(message = mensagem, actionLabel = acao, duration = SnackbarDuration.Long)
            if (r == SnackbarResult.ActionPerformed) onAcao()
        }
    }
}
