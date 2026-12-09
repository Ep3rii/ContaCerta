package br.app.contacerta.ui.seguranca

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R
import br.app.contacerta.ui.components.AcaoJanela
import br.app.contacerta.ui.components.Janela
import br.app.contacerta.ui.components.TextoCorpo

/** Identificadores do diálogo de apagar dados para testes de UI. */
object TagsApagar {
    const val CONTINUAR = "apagar_continuar"
    const val CONFIRMAR = "apagar_confirmar"
}

/**
 * Dupla confirmação de "Apagar todos os dados deste aparelho" (FR-035a, US8-6).
 */
@Composable
fun DuplaConfirmacaoDialog(
    titulo: Int,
    texto: Int,
    tituloConfirmar: Int,
    textoConfirmar: Int,
    acao: Int,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit,
) {
    var segunda by remember { mutableStateOf(false) }
    Janela(
        stringResource(if (segunda) tituloConfirmar else titulo),
        onCancelar,
        if (segunda) {
            AcaoJanela(stringResource(acao), onConfirmar, TagsApagar.CONFIRMAR, perigo = true)
        } else {
            AcaoJanela(stringResource(R.string.apagar_continuar), { segunda = true }, TagsApagar.CONTINUAR)
        },
    ) { TextoCorpo(stringResource(if (segunda) textoConfirmar else texto)) }
}

/** "Apagar todos os dados deste aparelho" com os textos da US8-6. */
@Composable
fun ApagarDadosDialog(
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit,
): Unit =
    DuplaConfirmacaoDialog(
        R.string.apagar_titulo,
        R.string.apagar_texto,
        R.string.apagar_confirmar_titulo,
        R.string.apagar_confirmar_texto,
        R.string.apagar_confirmar,
        onConfirmar,
        onCancelar,
    )
