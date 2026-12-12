package br.app.contacerta.ui.lancamentos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.lancamento.AvisoDespesaEmDobro
import br.app.contacerta.domain.lancamento.CampoLancamento
import br.app.contacerta.domain.model.FormaTransacao
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Modalidade
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.ui.cadastros.rotulo
import br.app.contacerta.ui.components.BarraTitulo
import br.app.contacerta.ui.components.BotaoPrincipal
import br.app.contacerta.ui.components.CampoValorDestaque
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.components.EstadoVazio
import br.app.contacerta.ui.components.SeletorForma
import br.app.contacerta.ui.components.SeletorTipoLancamento
import br.app.contacerta.ui.components.TextoApoio
import br.app.contacerta.ui.components.TextoErro
import br.app.contacerta.ui.components.corTipo

/**
 * Formulário de lançamento (FR-001). [onConcluir] recebe a mensagem de confirmação e, num lançamento novo e simples, o
 * id que o aviso pode desfazer (spec 019, O5).
 */
@Composable
fun LancamentoFormScreen(
    onConcluir: (mensagem: String?, desfazer: Id?) -> Unit,
    viewModel: LancamentoFormViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val contexto = LocalResources.current
    val ciclo = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, ciclo) {
        // Só consome o "Salvo" com a tela em primeiro plano: fora dele, o evento espera em vez de se perder.
        ciclo.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.eventos.collect { if (it is EventoForm.Salvo) onConcluir(contexto.getString(R.string.salvo), it.desfazer) }
        }
    }
    LancamentoFormConteudo(
        estado = estado,
        acoes =
            AcoesForm(
                onTipo = viewModel::onTipo,
                onData = viewModel::onData,
                onConta = viewModel::onConta,
                onContaDestino = viewModel::onContaDestino,
                onDescricao = viewModel::onDescricao,
                onCategoria = viewModel::onCategoria,
                onSubcategoria = viewModel::onSubcategoria,
                onFaixa = viewModel::onFaixa,
                onValor = viewModel::onValor,
                onObservacao = viewModel::onObservacao,
                onRepetir = viewModel::onRepetir,
                onForma = viewModel::onForma,
                onModalidade = viewModel::onModalidade,
                onQuantidade = viewModel::onQuantidade,
                onEscopo = viewModel::salvarParcelas,
                onCancelarEscopo = viewModel::cancelarEscopo,
                onSalvar = viewModel::salvar,
                onVoltar = { onConcluir(null, null) },
            ),
        focarValor = !estado.editando,
    )
}

/** Formulário sem ViewModel (usado nos screenshots). "Salvar" fica fixo embaixo, acima do teclado. */
@Composable
fun LancamentoFormConteudo(
    estado: FormUiState,
    acoes: AcoesForm,
    focarValor: Boolean = false,
) {
    val disponivel = !estado.carregando && estado.indisponivel == null
    PerguntaEscopo(estado, acoes)
    Scaffold(
        topBar = {
            BarraTitulo(stringResource(if (estado.editando) R.string.form_titulo_editar else R.string.form_titulo_nova), acoes.onVoltar)
        },
        bottomBar = { if (disponivel) BotaoSalvar(estado, acoes.onSalvar) },
    ) { padding ->
        estado.indisponivel?.let {
            EstadoVazio(
                titulo =
                    stringResource(
                        if (it ==
                            Indisponivel.VARIOS_VALORES
                        ) {
                            R.string.erro_varios_valores
                        } else {
                            R.string.erro_nao_encontrado
                        },
                    ),
                texto = "",
                modifier = Modifier.padding(padding),
            )
        }
        if (!disponivel) return@Scaffold
        val f = estado.form
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SeletorTipoLancamento(f.tipo, acoes.onTipo)
            CampoValorDestaque(
                texto = f.valorTexto,
                onTextoChange = acoes.onValor,
                rotulo = stringResource(R.string.campo_valor),
                erro = estado.erro(CampoLancamento.VALOR),
                cor = corTipo(f.tipo),
                modifier = Modifier.testTag(TagsFormulario.VALOR),
                focarAoAbrir = focarValor,
            )
            Cartao(Modifier.fillMaxWidth()) { LinhasLancamento(estado, acoes) }
            if (AvisoDespesaEmDobro.mostrar(f, estado.categorias, estado.contas)) TextoErro(stringResource(R.string.aviso_despesa_em_dobro))
            SeletorForma(
                // Crédito só aparece na saída: entrada e transferência não são compra no cartão.
                FormaTransacao.entries.filter { it != FormaTransacao.CREDITO || f.tipo == TipoLancamento.SAIDA }.map {
                    it to
                        stringResource(it.rotulo())
                },
                f.forma,
                (
                    if (f.parcela !=
                        null
                    ) {
                        listOf(Modalidade.PARCELADO)
                    } else {
                        f.modalidadesPermitidas()
                    }
                ).map { it to stringResource(rotulo(f.forma!!, it)) },
                f.modalidade,
                acoes.onForma,
                acoes.onModalidade,
            )
            ParcelasDoFormulario(estado) { acoes.onQuantidade(CampoLancamento.PARCELAS, it) }
            if (f.tipo == TipoLancamento.SAIDA) FaixaDoFormulario(estado, acoes.onFaixa)
            TextoApoio(stringResource(R.string.form_salvo_no_aparelho), Modifier.fillMaxWidth(), TextAlign.Center)
        }
    }
}

/** Ao salvar uma parcela editada, pergunta a quais parcelas a mudança vale. */
@Composable
private fun PerguntaEscopo(
    estado: FormUiState,
    acoes: AcoesForm,
) {
    if (estado.perguntandoEscopo) {
        if (estado.form.parcela != null) {
            EscopoParcelaDialog(R.string.parcela_escopo_titulo, acoes.onEscopo, acoes.onCancelarEscopo)
        } else {
            EscopoParcelaDialog(R.string.serie_escopo_titulo, acoes.onEscopo, acoes.onCancelarEscopo, serie = true, todas = false)
        }
    }
}

@Composable
private fun BotaoSalvar(
    estado: FormUiState,
    onSalvar: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
        if (estado.falhaGravacao) TextoErro(stringResource(R.string.erro_gravacao), Modifier.padding(bottom = 8.dp))
        val texto =
            when (estado.form.tipo) {
                TipoLancamento.ENTRADA -> R.string.form_salvar_entrada
                TipoLancamento.TRANSFERENCIA -> R.string.form_salvar_transferencia
                else -> R.string.form_salvar_saida
            }
        BotaoPrincipal(stringResource(texto), onSalvar, Modifier.testTag(TagsFormulario.SALVAR), ativo = !estado.salvando)
    }
}
