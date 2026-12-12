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

/**
 * Pergunta se a mudança vale só para esta parcela, para ela e as próximas ou para todas. Com [serie], fala de um mês de
 * uma repetição (spec 021); [todas] falso esconde a opção "Todos" (ao editar, ela não se aplica).
 */
@Composable
fun EscopoParcelaDialog(
    @StringRes titulo: Int,
    onEscolher: (EscopoParcela) -> Unit,
    onCancelar: () -> Unit,
    perigo: Boolean = false,
    serie: Boolean = false,
    todas: Boolean = true,
) {
    Janela(stringResource(titulo), onCancelar) {
        (if (serie) ROTULOS_SERIE else ROTULOS).filter { todas || it.first != EscopoParcela.TODAS }.forEach { (escopo, textos) ->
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

private val ROTULOS_SERIE: List<Pair<EscopoParcela, Pair<Int, Int>>> =
    listOf(
        EscopoParcela.SO_ESTA to (R.string.serie_so_este to R.string.serie_so_este_desc),
        EscopoParcela.PROXIMAS to (R.string.serie_proximos to R.string.serie_proximos_desc),
        EscopoParcela.TODAS to (R.string.serie_todos to R.string.serie_todos_desc),
    )

private val ROTULOS: List<Pair<EscopoParcela, Pair<Int, Int>>> =
    listOf(
        EscopoParcela.SO_ESTA to (R.string.parcela_so_esta to R.string.parcela_so_esta_desc),
        EscopoParcela.PROXIMAS to (R.string.parcela_proximas to R.string.parcela_proximas_desc),
        EscopoParcela.TODAS to (R.string.parcela_todas to R.string.parcela_todas_desc),
    )
