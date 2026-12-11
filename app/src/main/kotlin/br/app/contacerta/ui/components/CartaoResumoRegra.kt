package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.calc.ResultadoRegra

/** Resumo da regra 50/30/20 no Início, do mês escolhido ([mes] aparece quando não é o de hoje). */
@Composable
internal fun CartaoResumoRegra(
    regra: ResultadoRegra,
    onDetalhes: () -> Unit,
    mes: String? = null,
) {
    Cartao(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TituloComAcao(R.string.inicio_regra, R.string.inicio_ver_detalhes, onDetalhes)
            // Fora do mês de hoje, o mês aparece para não confundir com o atual.
            mes?.let { TextoApoio(it) }
            if (regra.semReceitas) {
                TextoCorpo(stringResource(R.string.inicio_regra_sem_receitas))
            } else {
                regra.faixas.forEach { LinhaFaixa(it, regra.receitas) }
            }
        }
    }
}
