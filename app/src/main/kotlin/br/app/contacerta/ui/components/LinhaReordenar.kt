package br.app.contacerta.ui.components

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.model.Id
import br.app.contacerta.ui.contas.EstadoArraste
import br.app.contacerta.ui.contas.TagsReordenar

/** Conta na lista de reordenar: alça para arrastar e botões de subir e descer. */
@Composable
internal fun LinhaReordenar(
    nome: String,
    id: Id,
    posicao: Int,
    total: Int,
    arraste: EstadoArraste,
    onMover: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lugar = stringResource(R.string.reordenar_posicao, posicao + 1, total)
    val elevacao = if (arraste.arrastando == id) 8.dp else 0.dp
    Cartao(modifier.fillMaxWidth().padding(vertical = 4.dp), elevacao = elevacao) {
        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(48.dp)
                    .testTag(TagsReordenar.alca(id))
                    .pointerInput(id) {
                        detectDragGestures(
                            onDragStart = { arraste.iniciar(id) },
                            onDragEnd = arraste::terminar,
                            onDragCancel = arraste::terminar,
                        ) { mudanca, delta ->
                            mudanca.consume()
                            arraste.arrastar(delta.y)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.DragHandle, contentDescription = null) }
            Text(
                nome,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).semantics { stateDescription = lugar },
            )
            IconButton(onClick = { onMover(posicao - 1) }, enabled = posicao > 0, modifier = Modifier.testTag(TagsReordenar.subir(id))) {
                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = stringResource(R.string.reordenar_subir, nome))
            }
            IconButton(
                onClick = { onMover(posicao + 1) },
                enabled = posicao < total - 1,
                modifier = Modifier.testTag(TagsReordenar.descer(id)),
            ) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = stringResource(R.string.reordenar_descer, nome))
            }
        }
    }
}
