package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.app.contacerta.R

/** Estado vazio explicativo com ação opcional (edge case "primeira abertura sem dados"). */
@Composable
fun EstadoVazio(
    titulo: String,
    texto: String,
    modifier: Modifier = Modifier,
    acao: String? = null,
    onAcao: () -> Unit = {},
) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(titulo, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        Text(texto, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        if (acao != null) Button(onClick = onAcao) { Text(acao) }
    }
}

/** Estado de erro com "Tentar novamente". */
@Composable
fun EstadoErro(
    mensagem: String,
    modifier: Modifier = Modifier,
    onTentarNovamente: (() -> Unit)? = null,
) {
    EstadoVazio(
        titulo = mensagem,
        texto = "",
        modifier = modifier,
        acao = onTentarNovamente?.let { stringResource(R.string.tentar_novamente) },
        onAcao = { onTentarNovamente?.invoke() },
    )
}
