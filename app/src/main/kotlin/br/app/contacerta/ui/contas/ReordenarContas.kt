package br.app.contacerta.ui.contas

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import br.app.contacerta.R
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Id
import br.app.contacerta.ui.components.BotaoCompacto
import br.app.contacerta.ui.components.BotaoTexto
import br.app.contacerta.ui.components.LinhaReordenar
import br.app.contacerta.ui.components.TextoApoio
import br.app.contacerta.ui.components.TituloSecao

/** Cópia da lista com o item da posição [de] levado para a posição [para]. */
internal fun <T> List<T>.mover(
    de: Int,
    para: Int,
): List<T> = toMutableList().apply { add(para, removeAt(de)) }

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
            BotaoTexto(stringResource(R.string.cancelar), onCancelar, Modifier.testTag(TagsReordenar.CANCELAR))
            BotaoCompacto(
                stringResource(R.string.reordenar_concluir),
                { onConcluir(ordem) },
                Modifier.padding(start = 8.dp).testTag(TagsReordenar.CONCLUIR),
            )
        }
        TituloSecao(stringResource(R.string.reordenar_titulo), Modifier.padding(horizontal = 16.dp))
        TextoApoio(stringResource(R.string.reordenar_ajuda), Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        LazyColumn(
            state = lista,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            // Espaço para o botão "Novo lançamento", que flutua no canto inferior.
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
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
