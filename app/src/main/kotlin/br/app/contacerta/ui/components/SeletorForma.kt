package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selectableGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.model.FormaTransacao
import br.app.contacerta.domain.model.Modalidade

/** Identificadores do seletor de forma para testes de UI. */
object TagsForma {
    fun forma(f: FormaTransacao): String = "forma_${f.name}"

    fun modalidade(m: Modalidade): String = "modalidade_${m.name}"
}

/**
 * Forma de transação em pílulas e, embaixo, as opções daquela forma em botões de escolha única (spec 006, US2). Sem
 * forma escolhida (lançamento antigo) ou com uma opção só, só as pílulas aparecem.
 */
@Composable
fun SeletorForma(
    formas: List<Pair<FormaTransacao, String>>,
    forma: FormaTransacao?,
    modalidades: List<Pair<Modalidade, String>>,
    modalidade: Modalidade?,
    onForma: (FormaTransacao) -> Unit,
    onModalidade: (Modalidade) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TituloSecao(stringResource(R.string.forma_titulo))
        SeletorPilulas<FormaTransacao?>(formas, forma, { it?.let(onForma) }, { f -> f?.let(TagsForma::forma).orEmpty() })
        // Uma opção só não é escolha: o cartão some.
        if (modalidades.size > 1) {
            Cartao(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 8.dp).semantics { selectableGroup() }) {
                    modalidades.forEach { (m, nome) ->
                        OpcaoUnica(nome, m == modalidade, { onModalidade(m) }, Modifier.testTag(TagsForma.modalidade(m)))
                    }
                }
            }
        }
    }
}
