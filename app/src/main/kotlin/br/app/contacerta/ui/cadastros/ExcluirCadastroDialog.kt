package br.app.contacerta.ui.cadastros

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.model.Id
import br.app.contacerta.ui.components.SeletorOpcoes

/** Identificadores do diálogo de exclusão para testes de UI. */
object TagsExcluirCadastro {
    const val DESTINO = "excluir_destino"
    const val CONFIRMAR = "excluir_confirmar"
    const val ARQUIVAR = "excluir_arquivar"
}

/** Pedido de exclusão em andamento: o cadastro, quantos lançamentos o usam e os destinos possíveis. */
data class PedidoExclusao(
    val id: Id,
    val nome: String,
    val usos: Int,
    /** Destinos possíveis (id, nome), sem o próprio cadastro. */
    val destinos: List<Pair<Id, String>>,
    /** `true` quando é permitido não escolher destino (subcategoria → "Sem subcategoria"). */
    val destinoOpcional: Boolean = false,
)

/**
 * Exclusão de um cadastro (FR-016): sem uso, só confirma; em uso, exige escolher para onde vão os lançamentos,
 * com a alternativa de arquivar (que preserva o histórico).
 */
@Composable
fun ExcluirCadastroDialog(
    pedido: PedidoExclusao,
    onExcluir: (destino: Id?) -> Unit,
    onArquivar: (() -> Unit)?,
    onCancelar: () -> Unit,
) {
    val semDestino = stringResource(R.string.cadastro_sem_subcategoria)
    val opcoes: List<Pair<Id?, String>> =
        (if (pedido.destinoOpcional) listOf<Pair<Id?, String>>(null to semDestino) else emptyList()) + pedido.destinos
    var destino by rememberSaveable { mutableStateOf(if (pedido.destinoOpcional) null else pedido.destinos.firstOrNull()?.first) }
    val emUso = pedido.usos > 0
    val podeExcluir = !emUso || pedido.destinoOpcional || destino != null
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(stringResource(R.string.cadastro_excluir_titulo, pedido.nome)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    if (emUso) {
                        pluralStringResource(R.plurals.cadastro_excluir_em_uso, pedido.usos, pedido.usos)
                    } else {
                        stringResource(R.string.cadastro_excluir_sem_uso)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (emUso && opcoes.isNotEmpty()) {
                    SeletorOpcoes(
                        rotulo = stringResource(R.string.cadastro_destino),
                        opcoes = opcoes,
                        selecionado = destino,
                        onSelecionar = { destino = it },
                        tag = TagsExcluirCadastro.DESTINO,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onExcluir(destino)
            }, enabled = podeExcluir, modifier = Modifier.testTag(TagsExcluirCadastro.CONFIRMAR)) {
                Text(stringResource(R.string.excluir))
            }
        },
        dismissButton = {
            Column {
                if (emUso && onArquivar != null) {
                    TextButton(onClick = onArquivar, modifier = Modifier.testTag(TagsExcluirCadastro.ARQUIVAR)) {
                        Text(stringResource(R.string.cadastro_arquivar))
                    }
                }
                TextButton(onClick = onCancelar) { Text(stringResource(R.string.cancelar)) }
            }
        },
    )
}
