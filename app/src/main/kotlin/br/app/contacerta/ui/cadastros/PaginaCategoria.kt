package br.app.contacerta.ui.cadastros

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.lancamento.TiposDeCategoria
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Subcategoria
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.regra.GrupoInterno
import br.app.contacerta.ui.components.BarraTitulo
import br.app.contacerta.ui.components.BotaoAdicionar
import br.app.contacerta.ui.components.BotaoPrincipal
import br.app.contacerta.ui.components.BotaoTexto
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.components.DivisorCartao
import br.app.contacerta.ui.components.LinhaInterruptor
import br.app.contacerta.ui.components.LinhaNavegacao
import br.app.contacerta.ui.components.LinhaSelecao
import br.app.contacerta.ui.components.LinhaTexto
import br.app.contacerta.ui.components.TextoErro
import br.app.contacerta.ui.components.TituloSecao

/** Página de uma categoria, nova ou existente: nome, tipo, regra 50/30/20 e subcategorias. */
@Composable
fun PaginaCategoria(
    form: FormCategoria,
    estado: CadastrosUiState,
    acoes: AcoesCategoria,
) {
    Column(Modifier.fillMaxSize().imePadding()) {
        BarraTitulo(
            stringResource(if (form.id == null) R.string.categoria_nova_titulo else R.string.categoria_editar_titulo),
            acoes.onVoltar,
        )
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (estado.erroGravacao) TextoErro(stringResource(R.string.cadastro_erro_gravacao))
            Cartao(Modifier.fillMaxWidth()) { CamposCategoria(form, estado, acoes.onAlterar) }
            if (form.id != null) {
                Subcategorias(estado.subcategoriasPorCategoria[form.id].orEmpty(), acoes)
                BotaoTexto(
                    stringResource(R.string.categoria_excluir),
                    acoes.onExcluir,
                    Modifier.testTag(TagsCadastros.EXCLUIR),
                    perigo = true,
                )
            }
        }
        BotaoPrincipal(
            stringResource(R.string.salvar),
            acoes.onSalvar,
            Modifier.padding(horizontal = 20.dp, vertical = 12.dp).testTag(TagsCadastros.SALVAR),
        )
    }
}

@Composable
private fun CamposCategoria(
    form: FormCategoria,
    estado: CadastrosUiState,
    onAlterar: ((FormCategoria) -> FormCategoria) -> Unit,
) {
    LinhaTexto(
        stringResource(R.string.conta_nome),
        form.nome,
        { t -> onAlterar { it.copy(nome = t) } },
        form.erro?.let { stringResource(it.mensagem()) },
        Modifier.testTag(TagsCadastros.NOME),
        exemplo = stringResource(R.string.exemplo_categoria),
    )
    DivisorCartao()
    LinhaSelecao(
        stringResource(R.string.categoria_tipo),
        TiposDeCategoria.opcoes(estado.tipoOriginal(form)).map { it.name to stringResource(it.rotulo()) },
        form.tipo.name,
        null,
        { t -> onAlterar { it.copy(tipo = TipoCategoria.valueOf(t)) } },
        TagsCadastros.TIPO,
    )
    if (form.tipo.temRegra()) {
        DivisorCartao()
        LinhaSelecao(
            stringResource(R.string.regra_titulo),
            FaixaRegra.entries.map { it.name to it.nome() } +
                (SEM_REGRA to stringResource(R.string.categoria_regra_escolher)),
            estado.faixa(form.grupoPadraoId)?.name ?: SEM_REGRA,
            null,
            { opcao -> onAlterar { it.comRegra(FaixaRegra.entries.firstOrNull { f -> f.name == opcao }, estado) } },
            TagsCadastros.REGRA,
        )
    }
    if (form.id != null) {
        DivisorCartao()
        LinhaInterruptor(
            stringResource(R.string.categoria_arquivada),
            null,
            form.arquivada,
            { v -> onAlterar { it.copy(arquivada = v) } },
            Modifier.testTag(TagsCadastros.ARQUIVADO),
        )
    }
}

@Composable
private fun Subcategorias(
    subcategorias: List<Subcategoria>,
    acoes: AcoesCategoria,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TituloSecao(stringResource(R.string.subcategorias))
        Cartao(Modifier.fillMaxWidth()) {
            subcategorias.forEach { s ->
                LinhaNavegacao(
                    s.nome,
                    { acoes.onSubcategoria(s) },
                    Modifier.testTag(TagsCadastros.subcategoria(s.id)),
                    detalhe = stringResource(R.string.contas_arquivada).takeIf { s.arquivada },
                )
                DivisorCartao()
            }
            BotaoAdicionar(
                stringResource(R.string.subcategoria_nova),
                acoes.onNovaSubcategoria,
                Modifier.padding(horizontal = 4.dp).testTag(TagsCadastros.NOVA_SUBCATEGORIA),
            )
        }
    }
}

private const val SEM_REGRA = "ESCOLHER"

private fun FormCategoria.comRegra(
    faixa: FaixaRegra?,
    estado: CadastrosUiState,
): FormCategoria = copy(grupoPadraoId = faixa?.let { GrupoInterno.escolher(it, grupoPadraoId, estado.grupos) })

/** Tipo gravado da categoria em edição: trocar para saída ou entrada não some com a opção antiga. */
private fun CadastrosUiState.tipoOriginal(form: FormCategoria): TipoCategoria =
    categorias.firstOrNull { it.id == form.id }?.tipo ?: form.tipo
