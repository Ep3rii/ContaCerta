package br.app.contacerta.ui.lancamentos

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R
import br.app.contacerta.domain.lancamento.EscopoParcela
import br.app.contacerta.ui.components.Janela
import br.app.contacerta.ui.components.OpcaoDescrita

/** Pergunta se a mudança vale só para esta parcela, para ela e as próximas ou para todas. */
@Composable
fun EscopoParcelaDialog(
    @StringRes titulo: Int,
    onEscolher: (EscopoParcela) -> Unit,
    onCancelar: () -> Unit,
    perigo: Boolean = false,
) {
    Janela(stringResource(titulo), onCancelar) {
        ROTULOS.forEach { (escopo, textos) ->
            OpcaoDescrita(
                stringResource(textos.first),
                stringResource(textos.second),
                { onEscolher(escopo) },
                Modifier.testTag(TagsFormulario.escopo(escopo)),
                // Ao excluir, só a opção que apaga tudo fica em vermelho.
                perigo = perigo && escopo == EscopoParcela.TODAS,
            )
        }
    }
}

private val ROTULOS: List<Pair<EscopoParcela, Pair<Int, Int>>> =
    listOf(
        EscopoParcela.SO_ESTA to (R.string.parcela_so_esta to R.string.parcela_so_esta_desc),
        EscopoParcela.PROXIMAS to (R.string.parcela_proximas to R.string.parcela_proximas_desc),
        EscopoParcela.TODAS to (R.string.parcela_todas to R.string.parcela_todas_desc),
    )
