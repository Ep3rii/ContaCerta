package br.app.contacerta.ui.categorias

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.ui.components.BotaoContorno
import br.app.contacerta.ui.components.CartaoAlertas
import br.app.contacerta.ui.components.CartaoFaixa
import br.app.contacerta.ui.components.CartaoFuturo
import br.app.contacerta.ui.components.CartaoRosca
import br.app.contacerta.ui.components.TextoCartao
import br.app.contacerta.ui.components.TituloSecao

/** Tudo o que vem antes da lista de categorias. */
@Composable
internal fun ResumoRegra(
    estado: CategoriasUiState,
    acoes: AcoesRegra,
) {
    val regra = estado.regra
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (regra.semReceitas) {
            TextoCartao(stringResource(R.string.regra_sem_receitas), Modifier.testTag(TagsCategorias.SEM_RECEITAS))
        } else {
            CartaoRosca(regra, regra.totalDestinado(estado.totalDespesas), Modifier.testTag(TagsCategorias.REGRA))
            val escala = escalaBarras(regra)
            regra.faixas.forEach { CartaoFaixa(it, regra, escala, Modifier.testTag(TagsCategorias.faixa(it.faixa))) }
            val falta = regra.faixa(FaixaRegra.FUTURO)?.let(regra::diferenca)?.takeIf { it.isPositive }
            falta?.let { CartaoFuturo(it, acoes.onGuardar, Modifier.testTag(TagsCategorias.GUARDAR)) }
        }
        BotaoContorno(stringResource(R.string.regra_ajustar_metas), acoes.onAjustarMetas, Modifier.testTag(TagsCategorias.AJUSTAR_METAS))
        CartaoAlertas(estado.alertas, Modifier.testTag(TagsCategorias.ALERTAS))
        TituloSecao(stringResource(R.string.categorias_despesas))
        if (estado.despesas.isEmpty()) TextoCartao(stringResource(R.string.categorias_sem_despesas))
    }
}
