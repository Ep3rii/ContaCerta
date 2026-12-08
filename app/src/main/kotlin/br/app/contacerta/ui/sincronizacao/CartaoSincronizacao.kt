package br.app.contacerta.ui.sincronizacao

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.ui.components.CartaoSincronizacaoConteudo

/** Sincronização resumida na aba Contas (spec 003). Ligar exige escolher arquivo e senha, então abre a tela completa. */
@Composable
fun CartaoSincronizacao(
    onAbrir: () -> Unit,
    viewModel: SincronizacaoViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    var confirmarDesligar by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { viewModel.recarregar() }
    CartaoSincronizacaoConteudo(
        estado,
        onAbrir = onAbrir,
        onAlternar = { ligar -> if (ligar) onAbrir() else confirmarDesligar = true },
        onAtualizar = viewModel::atualizar,
    )
    if (confirmarDesligar) DesligarDialog(viewModel::desligar) { confirmarDesligar = false }
}
