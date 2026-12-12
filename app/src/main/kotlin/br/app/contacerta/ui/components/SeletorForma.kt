package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.model.FormaTransacao
import br.app.contacerta.domain.model.Modalidade

/** Identificadores do seletor de forma para testes de UI. */
object TagsForma {
    fun forma(f: FormaTransacao): String = "forma_${f.name}"

    const val MODALIDADE = "forma_modalidade"
}

/**
 * Forma de transação em pílulas e, embaixo, a linha "Como" com as opções daquela forma (spec 006, US2; spec 017). Sem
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
        // Uma opção só não é escolha: a linha some. Com mais de uma, uma linha "Como" que abre as opções (spec 017, P1),
        // em vez de um cartão alto com todas à vista.
        if (modalidades.size > 1) {
            Cartao(Modifier.fillMaxWidth()) {
                LinhaSelecao(
                    stringResource(R.string.forma_como),
                    modalidades.map { (m, nome) -> m.name to nome },
                    modalidade?.name,
                    null,
                    { nome -> onModalidade(Modalidade.valueOf(nome)) },
                    TagsForma.MODALIDADE,
                )
            }
        }
    }
}
