package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.ui.visaogeral.VistaRelatorio

/** Troca entre a visão geral e a regra 50/30/20 dentro da aba Relatórios (spec 019, O2). */
@Composable
fun FaixaDeVistas(
    vista: VistaRelatorio,
    onVista: (VistaRelatorio) -> Unit,
) {
    FaixaSegmentada(
        listOf(
            VistaRelatorio.VISAO_GERAL to stringResource(R.string.vg_bloco_visao_geral),
            VistaRelatorio.REGRA to stringResource(R.string.regra_titulo),
        ),
        vista,
        onVista,
        { "vista_${it.name}" },
        Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
    )
}
