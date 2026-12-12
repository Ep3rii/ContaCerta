package br.app.contacerta.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R
import br.app.contacerta.domain.calc.SelecaoDeDatas
import br.app.contacerta.domain.format.DataBr
import kotlinx.datetime.LocalDate

/**
 * Escolhe a primeira e a última data de um período (spec 020): os campos De e Até mostram o que já foi escolhido e qual
 * deles recebe o próximo toque; os atalhos preenchem os dois de uma vez; "Aplicar" diz o período e só fica ativo com as
 * duas datas. [atual] vem marcado só quando o período já era personalizado.
 */
@Composable
fun DialogoIntervalo(
    atual: ClosedRange<LocalDate>?,
    onDatas: (LocalDate, LocalDate) -> Unit,
    onFechar: () -> Unit,
) {
    var inicio by rememberSaveable { mutableStateOf(atual?.start?.toString()) }
    var fim by rememberSaveable { mutableStateOf(atual?.endInclusive?.toString()) }
    var editandoFim by rememberSaveable { mutableStateOf(atual != null) }
    // Muda a cada atalho, para o calendário abrir no mês do novo começo.
    var versao by rememberSaveable { mutableIntStateOf(0) }
    val selecao = SelecaoDeDatas(inicio?.let(LocalDate::parse), fim?.let(LocalDate::parse), intervalo = true, editandoFim)
    val usar = { s: SelecaoDeDatas ->
        inicio = s.inicio?.toString()
        fim = s.fim?.toString()
        editandoFim = s.editandoFim
    }
    val hoje = hojeNoAparelho()
    val datas = selecao.datas()
    val ok =
        AcaoJanela(
            datas?.let { stringResource(R.string.datas_aplicar_periodo, intervaloCurto(it, hoje)) }
                ?: stringResource(R.string.datas_aplicar),
            {
                datas?.let { onDatas(it.start, it.endInclusive) }
                onFechar()
            },
            TagsPeriodo.DATAS_OK,
            ativo = datas != null,
        )
    Janela(stringResource(R.string.calendario_periodo), onFechar, ok) {
        CamposDeDatas(selecao, { usar(selecao.editarInicio()) }, { usar(selecao.editarFim()) })
        FaixaDeAtalhos { a ->
            val d = a.intervalo(hoje)
            usar(SelecaoDeDatas(d.start, d.endInclusive, intervalo = true, editandoFim = true))
            versao++
        }
        TextoApoio(stringResource(if (selecao.editandoFim) R.string.datas_dica_ate else R.string.datas_dica_de))
        key(versao) { Calendario(selecao, hoje, { usar(selecao.tocar(it)) }) }
    }
}

/** "05/12 a 20/12" no ano de [hoje]; com outro ano, as datas completas. */
private fun intervaloCurto(
    datas: ClosedRange<LocalDate>,
    hoje: LocalDate,
): String {
    val curta = { d: LocalDate ->
        if (d.year == hoje.year) "%02d/%02d".format(d.day, d.month.ordinal + 1) else DataBr.formatar(d)
    }
    return if (datas.start == datas.endInclusive) curta(datas.start) else "${curta(datas.start)} a ${curta(datas.endInclusive)}"
}
