package br.app.contacerta.ui.mais

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.app.contacerta.R

/** Tela "Sobre" (T167): versão, privacidade e bibliotecas de código aberto. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SobreScreen(
    versao: String,
    onVoltar: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.sobre_titulo)) },
                navigationIcon = {
                    IconButton(onClick = onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.voltar))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                modifier =
                    Modifier.semantics {
                        heading()
                    },
            )
            Text(stringResource(R.string.sobre_versao, versao), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.sobre_descricao))
            Titulo(R.string.sobre_privacidade_titulo)
            Text(stringResource(R.string.sobre_privacidade))
            Titulo(R.string.sobre_bibliotecas_titulo)
            Text(stringResource(R.string.sobre_bibliotecas))
        }
    }
}

@Composable
private fun Titulo(texto: Int) {
    Text(stringResource(texto), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
}
