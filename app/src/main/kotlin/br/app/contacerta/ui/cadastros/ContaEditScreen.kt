package br.app.contacerta.ui.cadastros

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.ui.components.AmostraDeCor
import br.app.contacerta.ui.components.BotaoIcone
import br.app.contacerta.ui.components.BotaoPrincipal
import br.app.contacerta.ui.components.CampoMoeda
import br.app.contacerta.ui.components.CampoTexto
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.components.LinhaInterruptor
import br.app.contacerta.ui.components.OpcaoDeIcone
import br.app.contacerta.ui.components.SeletorOpcoes
import br.app.contacerta.ui.components.TelaComTitulo
import br.app.contacerta.ui.components.TextoApoio
import br.app.contacerta.ui.components.TextoErro
import br.app.contacerta.ui.components.TituloSecao
import br.app.contacerta.ui.contas.ICONES_CONTA
import br.app.contacerta.ui.contas.PALETA_CONTAS
import br.app.contacerta.ui.contas.ROTULOS_ICONE
import br.app.contacerta.ui.contas.rotulo

/** Criar ou editar uma conta (FR-013): nome, tipo, saldo inicial, cor, ícone, arquivar e excluir com destino. */
@Composable
fun ContaEditScreen(
    onConcluir: () -> Unit,
    viewModel: ContaEditViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.concluido.collect { onConcluir() } }
    TelaComTitulo(stringResource(if (estado.novo) R.string.conta_nova_titulo else R.string.conta_editar_titulo), onConcluir, acao = {
        if (!estado.novo) {
            BotaoIcone(
                Icons.Filled.Delete,
                stringResource(R.string.excluir),
                viewModel::pedirExclusao,
                Modifier.testTag(TagsContaEdit.EXCLUIR),
            )
        }
    }) {
        if (!estado.carregando) {
            ContaEditConteudo(
                estado,
                AcoesContaEdit(viewModel::alterar, viewModel::escolherTipo, viewModel::salvar, viewModel::pedirExclusao),
                Modifier,
            )
        }
    }
    estado.excluindo?.let { pedido ->
        ExcluirCadastroDialog(
            pedido,
            onExcluir = viewModel::excluir,
            onArquivar = viewModel::arquivar,
            onCancelar = viewModel::cancelarExclusao,
        )
    }
}

/** Formulário sem estado (usado também nos screenshots). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContaEditConteudo(
    estado: ContaEditUiState,
    acoes: AcoesContaEdit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val erroNome =
            when {
                ErroConta.NOME_OBRIGATORIO in estado.erros -> stringResource(R.string.erro_obrigatorio)
                ErroConta.NOME_LONGO in estado.erros -> stringResource(R.string.erro_texto_longo)
                ErroConta.NOME_DUPLICADO in estado.erros -> stringResource(R.string.erro_nome_duplicado)
                else -> null
            }
        CampoTexto(
            estado.nome,
            { t -> acoes.alterar { it.copy(nome = t.take(Conta.NOME_MAX + 1)) } },
            stringResource(R.string.conta_nome),
            Modifier.testTag(TagsContaEdit.NOME),
            erroNome,
        )
        SeletorOpcoes(
            rotulo = stringResource(R.string.conta_tipo),
            opcoes = TipoConta.entries.map { it to stringResource(it.rotulo()) },
            selecionado = estado.tipo,
            onSelecionar = acoes.escolherTipo,
            tag = TagsContaEdit.TIPO,
            modifier = Modifier.fillMaxWidth(),
        )
        // O cartão de crédito não tem saldo inicial: o que ele deve está nas faturas.
        if (estado.tipo != TipoConta.CARTAO_CREDITO) {
            CampoMoeda(
                texto = estado.saldoTexto,
                onTextoChange = { t -> acoes.alterar { it.copy(saldoTexto = t) } },
                rotulo = stringResource(R.string.conta_saldo_inicial),
                erro = if (ErroConta.SALDO_INVALIDO in estado.erros) stringResource(R.string.erro_valor_invalido) else null,
                modifier = Modifier.testTag(TagsContaEdit.SALDO),
                permiteNegativo = true,
            )
        }
        if (estado.tipo == TipoConta.CARTAO_CREDITO) DiasDaFatura(estado, acoes)
        TituloSecao(stringResource(R.string.conta_cor))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PALETA_CONTAS.forEachIndexed { i, cor ->
                AmostraDeCor(Color(cor), stringResource(R.string.cor_numero, i + 1), cor == estado.cor, {
                    acoes.alterar { it.copy(cor = cor) }
                })
            }
        }
        TituloSecao(stringResource(R.string.conta_icone))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ICONES_CONTA.forEach { (chave, icone) ->
                val descricao = ROTULOS_ICONE[chave]?.let { stringResource(it) }
                OpcaoDeIcone(icone, descricao, chave == estado.icone, { acoes.alterar { it.copy(icone = chave) } })
            }
        }
        if (!estado.novo) {
            Cartao(Modifier.fillMaxWidth()) {
                LinhaInterruptor(
                    stringResource(R.string.conta_arquivada),
                    null,
                    estado.arquivada,
                    { v -> acoes.alterar { it.copy(arquivada = v) } },
                    Modifier.testTag(TagsContaEdit.ARQUIVADA),
                )
            }
        }
        if (ErroConta.GRAVACAO in estado.erros) TextoErro(stringResource(R.string.cadastro_erro_gravacao))
        BotaoPrincipal(stringResource(R.string.salvar), acoes.salvar, Modifier.testTag(TagsContaEdit.SALVAR))
    }
}

/** Dias de fechamento e vencimento da fatura do cartão de crédito (spec 006, US3). */
@Composable
private fun DiasDaFatura(
    estado: ContaEditUiState,
    acoes: AcoesContaEdit,
) {
    val erroDia = stringResource(R.string.erro_dia_fatura)
    CampoTexto(
        estado.fechamentoTexto,
        { t -> acoes.alterar { it.copy(fechamentoTexto = t.filter(Char::isDigit).take(2)) } },
        stringResource(R.string.conta_dia_fechamento),
        Modifier.testTag(TagsContaEdit.FECHAMENTO),
        erroDia.takeIf { ErroConta.DIA_FECHAMENTO in estado.erros },
        teclado = KeyboardType.Number,
    )
    CampoTexto(
        estado.vencimentoTexto,
        { t -> acoes.alterar { it.copy(vencimentoTexto = t.filter(Char::isDigit).take(2)) } },
        stringResource(R.string.conta_dia_vencimento),
        Modifier.testTag(TagsContaEdit.VENCIMENTO),
        erroDia.takeIf { ErroConta.DIA_VENCIMENTO in estado.erros },
        teclado = KeyboardType.Number,
    )
    TextoApoio(stringResource(R.string.conta_cartao_ajuda))
}
