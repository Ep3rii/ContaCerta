package br.app.contacerta.ui.lancamentos

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.lancamento.CampoLancamento
import br.app.contacerta.domain.lancamento.ErroCampo
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.ui.cadastros.rotulo
import br.app.contacerta.ui.components.LinhaData
import br.app.contacerta.ui.components.LinhaInterruptor
import br.app.contacerta.ui.components.LinhaSelecao
import br.app.contacerta.ui.components.LinhaTexto

@Composable
internal fun FormUiState.erro(campo: CampoLancamento): String? = erros[campo]?.let { stringResource(mensagemErro(it)) }

@Composable
internal fun LinhasLancamento(
    estado: FormUiState,
    acoes: AcoesForm,
) {
    val f = estado.form
    val contas = estado.contas.map { it.id to it.nome }
    val divisor = @Composable { HorizontalDivider(Modifier.padding(horizontal = 16.dp)) }
    LinhaTexto(
        rotulo = stringResource(R.string.campo_descricao),
        texto = f.descricao,
        onTextoChange = { acoes.onDescricao(it.take(Lancamento.DESCRICAO_MAX + 1)) },
        erro = estado.erro(CampoLancamento.DESCRICAO),
        modifier = Modifier.testTag(TagsFormulario.DESCRICAO),
    )
    divisor()
    if (f.tipo == TipoLancamento.TRANSFERENCIA) {
        LinhaSelecao(
            stringResource(R.string.form_de),
            contas,
            f.contaId,
            estado.erro(CampoLancamento.CONTA),
            acoes.onConta,
            TagsFormulario.CONTA,
        )
        divisor()
        LinhaSelecao(
            stringResource(R.string.form_para),
            contas,
            f.contaDestinoId,
            estado.erro(CampoLancamento.CONTA_DESTINO),
            acoes.onContaDestino,
            TagsFormulario.CONTA_DESTINO,
        )
        divisor()
        LinhasCategoria(estado, acoes, divisor)
    } else {
        LinhasCategoria(estado, acoes, divisor)
        LinhaSelecao(
            stringResource(R.string.campo_conta),
            contas,
            f.contaId,
            estado.erro(CampoLancamento.CONTA),
            acoes.onConta,
            TagsFormulario.CONTA,
        )
        divisor()
    }
    LinhaData(stringResource(R.string.campo_data), f.data, estado.erro(CampoLancamento.DATA), acoes.onData)
    divisor()
    LinhaInterruptor(
        stringResource(R.string.form_repetir),
        stringResource(R.string.form_repetir_ajuda).takeIf { f.repetir },
        f.repetir,
        acoes.onRepetir,
        Modifier.testTag(TagsFormulario.REPETIR),
    )
    divisor()
    LinhaTexto(
        rotulo = stringResource(R.string.campo_observacao),
        texto = f.observacao,
        onTextoChange = acoes.onObservacao,
        erro = estado.erro(CampoLancamento.OBSERVACAO),
        umaLinha = false,
    )
}

@Composable
private fun LinhasCategoria(
    estado: FormUiState,
    acoes: AcoesForm,
    divisor: @Composable () -> Unit,
) {
    val f = estado.form
    LinhaSelecao(
        stringResource(R.string.campo_categoria),
        estado.categorias.map { it.id to it.nome },
        f.categoriaId,
        estado.erro(CampoLancamento.CATEGORIA),
        acoes.onCategoria,
        TagsFormulario.CATEGORIA,
    )
    if (estado.sugestaoAplicada) {
        Text(
            stringResource(R.string.sugestao_aplicada),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    divisor()
    if (estado.subcategorias.isNotEmpty()) {
        LinhaSelecao(
            stringResource(R.string.form_subcategoria),
            listOf("" to stringResource(R.string.nenhuma)) + estado.subcategorias.map { it.id to it.nome },
            f.subcategoriaId ?: "",
            estado.erro(CampoLancamento.SUBCATEGORIA),
            { acoes.onSubcategoria(it.ifEmpty { null }) },
            TagsFormulario.SUBCATEGORIA,
        )
        divisor()
    }
}

private fun mensagemErro(e: ErroCampo): Int =
    when (e) {
        ErroCampo.OBRIGATORIO -> R.string.erro_obrigatorio
        ErroCampo.TEXTO_LONGO -> R.string.erro_texto_longo
        ErroCampo.VALOR_ZERO -> R.string.erro_valor_zero
        ErroCampo.VALOR_INVALIDO -> R.string.erro_valor_invalido
        ErroCampo.VALOR_ACIMA_LIMITE -> R.string.erro_valor_limite
        ErroCampo.CONTA_ARQUIVADA -> R.string.erro_conta_arquivada
        ErroCampo.MESMA_CONTA -> R.string.erro_mesma_conta
        ErroCampo.SUBCATEGORIA_INVALIDA -> R.string.erro_subcategoria
        ErroCampo.CATEGORIA_INCOMPATIVEL -> R.string.erro_categoria_incompativel
        ErroCampo.REPETICAO_ANTIGA -> R.string.erro_repeticao_antiga
    }
