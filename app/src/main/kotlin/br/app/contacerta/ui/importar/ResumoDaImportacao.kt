package br.app.contacerta.ui.importar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.importacao.ModoImportacao
import br.app.contacerta.domain.importacao.ResumoImportacao
import br.app.contacerta.domain.seed.ListaSugerida
import br.app.contacerta.ui.components.AcaoJanela
import br.app.contacerta.ui.components.BotaoContorno
import br.app.contacerta.ui.components.BotaoPrincipal
import br.app.contacerta.ui.components.BotaoTexto
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.components.DivisorCartao
import br.app.contacerta.ui.components.Janela
import br.app.contacerta.ui.components.LinhaNumero
import br.app.contacerta.ui.components.TextoApoio
import br.app.contacerta.ui.components.TextoCorpo
import br.app.contacerta.ui.components.TituloTela

@Composable
internal fun ResumoDaImportacao(
    etapa: EtapaImportacao.Resumo,
    acoes: AcoesImportar,
) {
    val plano = etapa.plano
    val r = plano.resumo
    TituloTela(stringResource(R.string.importar_resumo_titulo, plano.nomeArquivo))
    val substituir = plano.modo == ModoImportacao.SUBSTITUIR
    TextoApoio(stringResource(if (substituir) R.string.importar_modo_substituir_info else R.string.importar_modo_acrescentar_info))
    Cartao(Modifier.fillMaxWidth().testTag(TagsImportar.RESUMO)) {
        Column(Modifier.padding(vertical = 8.dp)) {
            LinhaNumero(stringResource(R.string.importar_a_importar), r.importados, destaque = true)
            if (plano.modo == ModoImportacao.ACRESCENTAR) LinhaNumero(stringResource(R.string.importar_duplicados), r.duplicados)
            LinhaNumero(stringResource(R.string.importar_sem_data), r.semData)
            LinhaNumero(stringResource(R.string.importar_sem_valor), r.semValor)
            if (r.invalidas > 0) LinhaNumero(stringResource(R.string.importar_invalidas), r.invalidas)
        }
    }
    ListasDaImportacao(r)
    RevisaoDaImportacao(etapa, acoes)
    if (r.importados == 0) TextoCorpo(stringResource(R.string.importar_nada))
    // Algo saiu errado (coluna trocada, compra como entrada): a pessoa ajusta as colunas (spec 010).
    BotaoTexto(stringResource(R.string.mapa_ajustar), acoes.ajustarColunas, Modifier.testTag(TagsImportar.AJUSTAR))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        BotaoContorno(stringResource(R.string.cancelar), acoes.cancelar, Modifier.weight(1f).testTag(TagsImportar.CANCELAR))
        BotaoPrincipal(
            stringResource(R.string.importar_confirmar),
            acoes.importar,
            Modifier.weight(1f).testTag(TagsImportar.CONFIRMAR),
            ativo = r.importados > 0,
        )
    }
    if (etapa.confirmandoSubstituir) {
        Janela(
            stringResource(R.string.importar_substituir_confirmacao_titulo),
            acoes.voltarDaConfirmacao,
            AcaoJanela(stringResource(R.string.importar_substituir), acoes.importar, perigo = true),
        ) { TextoCorpo(pluralStringResource(R.plurals.importar_substituir_confirmacao_texto, r.importados, r.importados)) }
    }
}

@Composable
private fun ListasDaImportacao(r: ResumoImportacao) {
    val itens =
        listOfNotNull(
            r.abasLidas.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.importar_abas_lidas, it.joinToString(", ")) },
            r.abasIgnoradas.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.importar_abas_ignoradas, it.joinToString(", ")) },
            r.contasCriadas.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.importar_contas_criadas, it.joinToString(", ")) },
            r.categoriasCriadas.takeIf {
                it.isNotEmpty()
            }?.let { stringResource(R.string.importar_categorias_criadas, it.joinToString(", ")) },
            r.subcategoriasCriadas.takeIf {
                it.isNotEmpty()
            }?.let { stringResource(R.string.importar_subcategorias_criadas, it.joinToString(", ")) },
            r.gruposCriados.filterNot(ListaSugerida::conheceGrupo).takeIf {
                it.isNotEmpty()
            }?.let { stringResource(R.string.importar_grupos_fora, it.joinToString(", ")) },
        )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        itens.forEachIndexed { i, texto ->
            if (i > 0) DivisorCartao()
            TextoCorpo(texto)
        }
    }
}
