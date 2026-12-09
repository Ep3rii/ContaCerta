package br.app.contacerta.ui.importar

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R
import br.app.contacerta.domain.format.DataBr
import br.app.contacerta.domain.format.MoedaBr
import br.app.contacerta.domain.importacao.MotivoProblema
import br.app.contacerta.ui.components.CartaoLinhaComProblema
import br.app.contacerta.ui.components.SeletorOpcoes
import br.app.contacerta.ui.components.TextoApoio
import br.app.contacerta.ui.components.TituloSecao

/** Linhas mostradas na revisão; as outras continuam de fora e são contadas no aviso. */
private const val LINHAS_MOSTRADAS = 30

/**
 * "Revisar antes de importar" no resumo (spec 011): linhas com problema para corrigir e categorias e contas novas que
 * podem virar existentes. Cada escolha refaz o resumo.
 */
@Composable
internal fun RevisaoDaImportacao(
    etapa: EtapaImportacao.Resumo,
    acoes: AcoesImportar,
) {
    val plano = etapa.plano
    val c = etapa.correcoes
    // Nomes novos do arquivo, inclusive os já trocados (para poder voltar atrás), sem os destinos escolhidos.
    val categorias = (plano.resumo.categoriasCriadas + c.categorias.keys).distinct() - c.categorias.values.toSet()
    val contas = (plano.resumo.contasCriadas + c.contas.keys).distinct() - c.contas.values.toSet()
    val trocaCategorias = categorias.isNotEmpty() && etapa.opcoes.categorias.isNotEmpty()
    val trocaContas = contas.isNotEmpty() && etapa.opcoes.contas.isNotEmpty()
    if (plano.problemas.isEmpty() && !trocaCategorias && !trocaContas) return
    TituloSecao(stringResource(R.string.revisao_titulo))
    if (plano.problemas.isNotEmpty()) LinhasComProblema(etapa, acoes)
    if (trocaCategorias) {
        TextoApoio(stringResource(R.string.revisao_categorias_texto))
        val todas = categorias.map { c.categorias[it] }.distinct().singleOrNull()
        SeletorOpcoes<String?>(
            stringResource(R.string.revisao_para_todas),
            listOf<Pair<String?, String>>(null to stringResource(R.string.revisao_criar_cada)) + etapa.opcoes.categorias.map { it to it },
            todas,
            { destino -> acoes.corrigir { it.comTodasCategorias(categorias, destino) } },
            TagsImportar.REVISAO_TODAS,
            Modifier.fillMaxWidth(),
        )
        categorias.forEachIndexed {
            i,
            nome,
            ->
            Troca(nome, c.categorias[nome], etapa.opcoes.categorias, "revisao_categoria_$i") { d ->
                acoes.corrigir { it.comCategoria(nome, d) }
            }
        }
    }
    if (trocaContas) {
        TextoApoio(stringResource(R.string.revisao_contas_texto))
        contas.forEachIndexed {
            i,
            nome,
            ->
            Troca(nome, c.contas[nome], etapa.opcoes.contas, "revisao_conta_$i") { d -> acoes.corrigir { it.comConta(nome, d) } }
        }
    }
}

@Composable
private fun LinhasComProblema(
    etapa: EtapaImportacao.Resumo,
    acoes: AcoesImportar,
) {
    var corrigindo by rememberSaveable { mutableStateOf<String?>(null) }
    val problemas = etapa.plano.problemas
    TextoApoio(stringResource(R.string.revisao_linhas_texto))
    problemas.take(LINHAS_MOSTRADAS).forEachIndexed { i, p ->
        val feita = etapa.correcoes.linhas[p.chave]
        CartaoLinhaComProblema(
            onde = stringResource(R.string.revisao_onde, p.numero, p.aba),
            descricao = p.rascunho.descricao,
            motivo =
                if (p.motivo == MotivoProblema.DATA) {
                    stringResource(R.string.revisao_motivo_data, p.textoData.ifBlank { "—" })
                } else {
                    stringResource(R.string.revisao_motivo_valor, p.textoValor)
                },
            correcao =
                feita?.let {
                    stringResource(
                        R.string.revisao_corrigida,
                        DataBr.formatar(it.data),
                        (if (it.saida) "−" else "+") + MoedaBr.formatar(it.valor),
                    )
                },
            rotuloAcao = stringResource(if (feita == null) R.string.revisao_corrigir else R.string.revisao_ignorar),
            onAcao = { if (feita == null) corrigindo = p.chave else acoes.corrigir { it.comLinha(p.chave, null) } },
            tag = TagsImportar.problema(i),
        )
    }
    if (problemas.size > LINHAS_MOSTRADAS) TextoApoio(stringResource(R.string.revisao_mais_linhas, problemas.size - LINHAS_MOSTRADAS))
    problemas.firstOrNull { it.chave == corrigindo }?.let { p ->
        JanelaCorrecaoLinha(p, { correcao ->
            acoes.corrigir { it.comLinha(p.chave, correcao) }
            corrigindo = null
        }, { corrigindo = null })
    }
}

/** Escolha entre criar o cadastro [nome] do arquivo ou usar um dos [existentes]. */
@Composable
private fun Troca(
    nome: String,
    destino: String?,
    existentes: List<String>,
    tag: String,
    onEscolher: (String?) -> Unit,
) {
    SeletorOpcoes<String?>(
        nome,
        listOf<Pair<String?, String>>(null to stringResource(R.string.revisao_criar, nome)) +
            existentes.map { it to stringResource(R.string.revisao_usar_existente, it) },
        destino,
        onEscolher,
        tag,
        Modifier.fillMaxWidth(),
    )
}
