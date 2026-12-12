package br.app.contacerta.ui.importar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.importacao.CampoPlanilha
import br.app.contacerta.domain.importacao.DuvidaDaAba
import br.app.contacerta.domain.importacao.OrdemData
import br.app.contacerta.domain.importacao.PreviaDaImportacao
import br.app.contacerta.domain.importacao.SentidoDoValor
import br.app.contacerta.ui.components.BotaoContorno
import br.app.contacerta.ui.components.BotaoPrincipal
import br.app.contacerta.ui.components.ColunaDaPlanilha
import br.app.contacerta.ui.components.FaixaSegmentada
import br.app.contacerta.ui.components.SeletorOpcoes
import br.app.contacerta.ui.components.TabelaPrevia
import br.app.contacerta.ui.components.TextoCorpo
import br.app.contacerta.ui.components.TextoErro
import br.app.contacerta.ui.components.TituloSecao
import br.app.contacerta.ui.components.TituloTela

/** Campos que a pessoa pode escolher para uma coluna, na ordem da lista. */
private val CAMPOS =
    listOf(
        CampoPlanilha.DATA to R.string.mapa_campo_data,
        CampoPlanilha.DESCRICAO to R.string.mapa_campo_descricao,
        CampoPlanilha.VALOR to R.string.mapa_campo_valor,
        CampoPlanilha.ENTRADA to R.string.mapa_campo_entrada,
        CampoPlanilha.SAIDA to R.string.mapa_campo_saida,
        CampoPlanilha.TIPO to R.string.mapa_campo_tipo,
        CampoPlanilha.CONTA to R.string.mapa_campo_conta,
        CampoPlanilha.CATEGORIA to R.string.mapa_campo_categoria,
        CampoPlanilha.SUBCATEGORIA to R.string.mapa_campo_subcategoria,
        CampoPlanilha.GRUPO to R.string.mapa_campo_grupo,
        CampoPlanilha.TRANSF_ENTRADA to R.string.mapa_campo_transf_entrada,
        CampoPlanilha.TRANSF_SAIDA to R.string.mapa_campo_transf_saida,
        CampoPlanilha.CONTA_VINCULADA to R.string.mapa_campo_conta_vinculada,
    )

/** Linhas oferecidas como cabeçalho. */
private const val LINHAS_CABECALHO = 20

/** Tela "Ajuste as colunas" (spec 010): só monta as peças com a [etapa] e as [acoes]. */
@Composable
internal fun AjusteDeColunas(
    etapa: EtapaImportacao.Mapeando,
    acoes: AcoesImportar,
) {
    val edicao = etapa.edicao
    val aba = edicao.aba
    val mapa = edicao.mapa
    TituloTela(stringResource(R.string.mapa_titulo))
    TextoCorpo(
        stringResource(
            when (aba.duvida) {
                DuvidaDaAba.SEM_CABECALHO -> R.string.mapa_motivo_sem_cabecalho
                DuvidaDaAba.SENTIDO_DO_VALOR -> R.string.mapa_motivo_sentido
                null -> R.string.mapa_motivo_ajuste
            },
            aba.nome,
        ),
    )
    if (edicao.abas.size > 1) {
        SeletorOpcoes(
            stringResource(R.string.mapa_aba),
            edicao.abas.map { it.nome to it.nome },
            aba.nome,
            { nome -> acoes.editarMapa { it.comAba(nome) } },
            TagsImportar.MAPA_ABA,
            Modifier.fillMaxWidth(),
        )
    }
    val semCabecalho = stringResource(R.string.mapa_sem_cabecalho)
    SeletorOpcoes<Int?>(
        stringResource(R.string.mapa_cabecalho),
        listOf<Pair<Int?, String>>(null to semCabecalho) +
            aba.linhas.take(LINHAS_CABECALHO).mapIndexedNotNull { i, linha ->
                linha.filter(String::isNotBlank).takeIf { it.isNotEmpty() }?.let {
                    i to
                        stringResource(R.string.mapa_linha, i + 1, it.joinToString(", "))
                }
            },
        mapa.linhaCabecalho,
        { linha -> acoes.editarMapa { it.comCabecalho(linha) } },
        TagsImportar.MAPA_CABECALHO,
        Modifier.fillMaxWidth(),
    )
    val opcoes =
        listOf<Pair<CampoPlanilha?, String>>(null to stringResource(R.string.mapa_campo_ignorar)) +
            CAMPOS.map { (c, r) -> c to stringResource(r) }
    aba.titulos(mapa).forEachIndexed { i, titulo ->
        ColunaDaPlanilha(titulo, aba.amostras(mapa, i), opcoes, mapa.colunas[i], { c ->
            acoes.editarMapa { it.comCampo(i, c) }
        }, TagsImportar.coluna(i))
    }
    if (mapa.temValorUnico) {
        TituloSecao(stringResource(R.string.mapa_positivos))
        FaixaSegmentada(
            listOf(
                SentidoDoValor.ENTRADA to stringResource(R.string.mapa_entradas),
                SentidoDoValor.SAIDA to stringResource(R.string.mapa_saidas),
            ),
            mapa.positivo,
            { s -> acoes.editarMapa { it.comPositivo(s) } },
            { "mapa_positivo_${it.name}" },
        )
    }
    if (aba.datasAmbiguas(mapa)) {
        TituloSecao(stringResource(R.string.mapa_datas))
        FaixaSegmentada(
            listOf(OrdemData.DIA_MES to stringResource(R.string.mapa_dia_mes), OrdemData.MES_DIA to stringResource(R.string.mapa_mes_dia)),
            mapa.ordem,
            { o -> acoes.editarMapa { it.comOrdem(o) } },
            { "mapa_ordem_${it.name}" },
        )
    }
    if (CampoPlanilha.CONTA !in mapa.colunas.values) {
        SeletorOpcoes<String?>(
            stringResource(R.string.mapa_conta),
            listOf<Pair<String?, String>>(null to stringResource(R.string.mapa_conta_aba, aba.nome)) + etapa.contas.map { it to it },
            mapa.conta,
            { conta -> acoes.editarMapa { it.comConta(conta) } },
            TagsImportar.MAPA_CONTA,
            Modifier.fillMaxWidth(),
        )
    }
    // Como as primeiras linhas vão entrar com este ajuste (spec 017, E7).
    PreviaDaImportacao.linhas(aba, mapa).takeIf { it.isNotEmpty() }?.let { previa ->
        TituloSecao(stringResource(R.string.previa_titulo))
        TabelaPrevia(previa)
    }
    if (!edicao.podeContinuar) TextoErro(stringResource(R.string.mapa_falta))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        BotaoContorno(stringResource(R.string.cancelar), acoes.cancelar, Modifier.weight(1f).testTag(TagsImportar.CANCELAR))
        BotaoPrincipal(
            stringResource(R.string.mapa_continuar),
            acoes.confirmarMapa,
            Modifier.weight(1f).testTag(TagsImportar.MAPA_CONTINUAR),
            ativo = edicao.podeContinuar,
        )
    }
}
