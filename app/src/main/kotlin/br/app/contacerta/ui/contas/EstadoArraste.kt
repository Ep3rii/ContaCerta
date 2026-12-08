package br.app.contacerta.ui.contas

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import br.app.contacerta.domain.model.Id

/** Ordem em edição e arraste em andamento. */
internal class EstadoArraste(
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
