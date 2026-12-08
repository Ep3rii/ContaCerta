package br.app.contacerta.ui.cadastros

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R
import br.app.contacerta.domain.model.Id
import br.app.contacerta.ui.components.AcaoJanela
import br.app.contacerta.ui.components.Janela
import br.app.contacerta.ui.components.SeletorOpcoes
import br.app.contacerta.ui.components.TextoCorpo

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
    Janela(
        stringResource(R.string.cadastro_excluir_titulo, pedido.nome),
        onCancelar,
        *listOfNotNull(
            onArquivar?.takeIf { emUso }?.let { AcaoJanela(stringResource(R.string.cadastro_arquivar), it, TagsExcluirCadastro.ARQUIVAR) },
            AcaoJanela(stringResource(R.string.excluir), { onExcluir(destino) }, TagsExcluirCadastro.CONFIRMAR, podeExcluir, perigo = true),
        ).toTypedArray(),
    ) {
        TextoCorpo(
            if (emUso) {
                pluralStringResource(R.plurals.cadastro_excluir_em_uso, pedido.usos, pedido.usos)
            } else {
                stringResource(R.string.cadastro_excluir_sem_uso)
            },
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
}
