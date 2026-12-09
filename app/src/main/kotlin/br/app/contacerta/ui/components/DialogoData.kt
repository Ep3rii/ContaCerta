package br.app.contacerta.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R
import br.app.contacerta.domain.calc.SelecaoDeDatas
import kotlinx.datetime.LocalDate

/** Calendário próprio para escolher uma data; abre em [data]. */
@Composable
fun DialogoData(
    data: LocalDate?,
    onDataChange: (LocalDate) -> Unit,
    onFechar: () -> Unit,
) {
    var escolhida by rememberSaveable { mutableStateOf(data?.toString()) }
    val selecao = SelecaoDeDatas(escolhida?.let(LocalDate::parse), escolhida?.let(LocalDate::parse), intervalo = false)
    val ok =
        AcaoJanela(stringResource(R.string.ok), {
            selecao.inicio?.let(onDataChange)
            onFechar()
        }, ativo = selecao.inicio != null)
    Janela(stringResource(R.string.selecionar_data), onFechar, ok) {
        Calendario(selecao, hojeNoAparelho(), { escolhida = it.toString() })
    }
}
