package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R

/**
 * Uma coluna da planilha na tela "Ajuste as colunas" (spec 010): o título, até três exemplos e a escolha do que ela é.
 */
@Composable
fun <T> ColunaDaPlanilha(
    titulo: String,
    exemplos: List<String>,
    opcoes: List<Pair<T, String>>,
    escolhida: T,
    onEscolher: (T) -> Unit,
    tag: String,
) {
    Cartao(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleSmall)
            TextoApoio(
                if (exemplos.isEmpty()) {
                    stringResource(
                        R.string.mapa_sem_exemplos,
                    )
                } else {
                    stringResource(R.string.mapa_exemplos, exemplos.joinToString(" · "))
                },
            )
            SeletorOpcoes(stringResource(R.string.mapa_e_a_coluna), opcoes, escolhida, onEscolher, tag, Modifier.fillMaxWidth())
        }
    }
}
