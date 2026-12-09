package br.app.contacerta.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.SelecaoDeDatas
import kotlinx.datetime.LocalDate

/** Escolhe a primeira e a última data de um período, no calendário próprio. Com uma data só, o período é aquele dia. */
@Composable
fun DialogoIntervalo(
    atual: ClosedRange<LocalDate>?,
    onDatas: (LocalDate, LocalDate) -> Unit,
    onFechar: () -> Unit,
) {
    var inicio by rememberSaveable { mutableStateOf(atual?.start?.toString()) }
    var fim by rememberSaveable { mutableStateOf(atual?.endInclusive?.toString()) }
    val selecao = SelecaoDeDatas(inicio?.let(LocalDate::parse), fim?.let(LocalDate::parse), intervalo = true)
    val datas = selecao.datas()
    val ok =
        AcaoJanela(stringResource(R.string.ok), {
            datas?.let { onDatas(it.start, it.endInclusive) }
            onFechar()
        }, TagsPeriodo.DATAS_OK, ativo = datas != null)
    Janela(stringResource(R.string.calendario_periodo), onFechar, ok) {
        TextoApoio(datas?.let { Periodo.entre(it.start, it.endInclusive).rotulo() } ?: stringResource(R.string.calendario_toque_inicio))
        Calendario(selecao, hojeNoAparelho(), {
            val nova = selecao.tocar(it)
            inicio = nova.inicio?.toString()
            fim = nova.fim?.toString()
        })
    }
}
