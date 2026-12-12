package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.error
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Linha de formulário dentro de um cartão: rótulo à esquerda (com o [apoio] em letra menor embaixo dele), conteúdo à
 * direita e o erro embaixo.
 */
@Composable
internal fun LinhaFormulario(
    rotulo: String,
    erro: String?,
    modifier: Modifier = Modifier,
    apoio: String? = null,
    conteudo: @Composable (Modifier) -> Unit,
) {
    Column(
        modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        val titulo = @Composable {
            Column {
                Text(rotulo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                apoio?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
        if (LocalDensity.current.fontScale > FONTE_EMPILHAR) {
            titulo()
            conteudo(Modifier.fillMaxWidth())
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                titulo()
                conteudo(Modifier.weight(1f))
            }
        }
        erro?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
    }
}

/** Acima desta escala de fonte, o rótulo fica em cima do valor em vez de ao lado (FR-037). */
internal const val FONTE_EMPILHAR = 1.3f

@Composable
internal fun estiloValor() = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.End)
