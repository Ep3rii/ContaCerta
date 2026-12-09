package br.app.contacerta.ui.seguranca

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.ui.components.AcaoJanela
import br.app.contacerta.ui.components.Janela
import br.app.contacerta.ui.components.OpcaoDescrita
import br.app.contacerta.ui.components.TextoCorpo
import br.app.contacerta.ui.components.formatarInstante

/** Exclusões recentes; tocar numa delas traz os lançamentos de volta. */
@Composable
fun RecuperarDialog(
    onFechar: () -> Unit,
    viewModel: RecuperarViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.carregar() }
    Janela(stringResource(R.string.recuperar_titulo), onFechar, AcaoJanela(stringResource(R.string.fechar), onFechar), cancelar = false) {
        estado.recuperados?.let { TextoCorpo(pluralStringResource(R.plurals.recuperar_feito, it, it)) }
        if (!estado.carregando) {
            TextoCorpo(stringResource(if (estado.exclusoes.isEmpty()) R.string.recuperar_vazio else R.string.recuperar_texto))
        }
        estado.exclusoes.forEach { e ->
            OpcaoDescrita(
                stringResource(R.string.recuperar_data, formatarInstante(e.instante)),
                pluralStringResource(R.plurals.recuperar_itens, e.quantidade, e.quantidade, e.exemplo),
                { viewModel.recuperar(e.instante) },
            )
        }
    }
}
