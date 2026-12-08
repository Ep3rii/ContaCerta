package br.app.contacerta.ui.contas

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import br.app.contacerta.R
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Id

/** Identificadores do modo "Reordenar contas" para testes de UI. */
object TagsReordenar {
    const val CONCLUIR = "reordenar_concluir"
    const val CANCELAR = "reordenar_cancelar"

    fun alca(id: Id) = "reordenar_alca_$id"

    fun subir(id: Id) = "reordenar_subir_$id"

    fun descer(id: Id) = "reordenar_descer_$id"
}

/** Cópia da lista com o item da posição [de] levado para a posição [para]. */
internal fun <T> List<T>.mover(
    de: Int,
    para: Int,
): List<T> = toMutableList().apply { add(para, removeAt(de)) }

/** Ordem em edição e arraste em andamento. */
private class EstadoArraste(
    val lista: LazyListState,
    private val ordem: () -> List<Id>,
    private val onOrdem: (List<Id>) -> Unit,
) {
    var arrastando by mutableStateOf<Id?>(null)
        private set
    var deslocamento by mutableFloatStateOf(0f)
        private set

    fun iniciar(id: Id) {
        arrastando = id
        deslocamento = 0f
    }

    fun terminar() {
        arrastar(0f) // o último movimento pode ter chegado antes do layout da troca anterior
        arrastando = null
        deslocamento = 0f
    }

    fun arrastar(dy: Float) {
        deslocamento += dy
        val layout = lista.layoutInfo
        val posicao = ordem().indexOf(arrastando)
        // Só troca com o layout em dia: logo após uma troca, as medidas ainda são as da ordem anterior.
        val item = layout.visibleItemsInfo.firstOrNull { it.key == arrastando && it.index == posicao } ?: return
        val centro = item.offset + deslocamento + item.size / 2f
        val alvo = layout.visibleItemsInfo.firstOrNull { it.key != arrastando && centro >= it.offset && centro <= it.offset + it.size }
        if (alvo != null) {
            // Sem isto, a lista acompanharia o primeiro item visível quando ele troca de lugar.
            lista.requestScrollToItem(lista.firstVisibleItemIndex, lista.firstVisibleItemScrollOffset)
            onOrdem(ordem().mover(posicao, alvo.index))
            deslocamento += item.offset - alvo.offset
        } else {
            rolarNaBorda(item.offset + deslocamento, item.size)
        }
    }

    /** Rola a lista quando o item arrastado passa da borda visível. */
    private fun rolarNaBorda(
        topo: Float,
        altura: Int,
    ) {
        val layout = lista.layoutInfo
        val excesso =
            when {
                topo < layout.viewportStartOffset -> topo - layout.viewportStartOffset
                topo + altura > layout.viewportEndOffset -> topo + altura - layout.viewportEndOffset
                else -> 0f
            }
        if (excesso != 0f) deslocamento += lista.dispatchRawDelta(excesso)
    }
}

/**
 * Modo "Reordenar contas": arrastar pela alça ou usar os botões de subir e descer (alternativa para o
 * TalkBack). A ordem só é gravada em "Concluir"; "Cancelar" e o botão voltar descartam.
 */
@Composable
fun ReordenarContas(
    contas: List<Conta>,
    onConcluir: (List<Id>) -> Unit,
    onCancelar: () -> Unit,
) {
    var ordem by rememberSaveable { mutableStateOf(contas.map { it.id }) }
    val lista = rememberLazyListState()
    val arraste = remember { EstadoArraste(lista, { ordem }, { ordem = it }) }
    val porId = contas.associateBy { it.id }
    BackHandler(onBack = onCancelar)
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = onCancelar, modifier = Modifier.testTag(TagsReordenar.CANCELAR)) {
                Text(stringResource(R.string.cancelar))
            }
            Button(onClick = { onConcluir(ordem) }, modifier = Modifier.padding(start = 8.dp).testTag(TagsReordenar.CONCLUIR)) {
                Text(stringResource(R.string.reordenar_concluir))
            }
        }
        Text(
            stringResource(R.string.reordenar_titulo),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp).semantics { heading() },
        )
        Text(
            stringResource(R.string.reordenar_ajuda),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        LazyColumn(
            state = lista,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            // Espaço para o botão "Novo lançamento", que flutua no canto inferior.
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        ) {
            itemsIndexed(ordem, key = { _, id -> id }) { i, id ->
                val arrastado = arraste.arrastando == id
                LinhaReordenar(
                    nome = porId[id]?.nome.orEmpty(),
                    id = id,
                    posicao = i,
                    total = ordem.size,
                    arraste = arraste,
                    onMover = { para -> ordem = ordem.mover(i, para) },
                    modifier =
                        if (arrastado) {
                            Modifier.zIndex(1f).graphicsLayer { translationY = arraste.deslocamento }
                        } else {
                            Modifier.animateItem()
                        },
                )
            }
        }
    }
}

@Composable
private fun LinhaReordenar(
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
    Card(modifier.fillMaxWidth().padding(vertical = 4.dp), elevation = CardDefaults.cardElevation(defaultElevation = elevacao)) {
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
