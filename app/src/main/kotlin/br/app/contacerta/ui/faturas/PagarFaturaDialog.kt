package br.app.contacerta.ui.faturas

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R
import br.app.contacerta.domain.calc.Fatura
import br.app.contacerta.domain.format.MoedaBr
import br.app.contacerta.domain.lancamento.ValidacaoLancamento
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Money
import br.app.contacerta.ui.components.AcaoJanela
import br.app.contacerta.ui.components.CampoMoeda
import br.app.contacerta.ui.components.Janela
import br.app.contacerta.ui.components.SeletorOpcoes
import br.app.contacerta.ui.components.TextoApoio
import br.app.contacerta.ui.components.TextoErro

/** Pagamento da fatura, no todo ou em parte: valor e conta de onde o dinheiro sai. */
@Composable
fun PagarFaturaDialog(
    fatura: Fatura,
    origens: List<Conta>,
    falha: Boolean,
    onPagar: (Id, Money) -> Unit,
    onCancelar: () -> Unit,
) {
    var valor by rememberSaveable { mutableStateOf(MoedaBr.formatarSemSimbolo(fatura.falta)) }
    var origem by rememberSaveable { mutableStateOf(origens.firstOrNull()?.id) }
    val interpretado = ValidacaoLancamento.valor(valor)
    val confirmar =
        AcaoJanela(
            stringResource(R.string.fatura_confirmar_pagamento),
            { origem?.let { o -> interpretado?.let { onPagar(o, it) } } },
            TagsFaturas.CONFIRMAR,
            ativo = origem != null && interpretado != null,
        )
    Janela(stringResource(R.string.fatura_pagar), onCancelar, confirmar) {
        CampoMoeda(valor, { valor = it }, stringResource(R.string.campo_valor), null, Modifier.testTag(TagsFaturas.VALOR))
        SeletorOpcoes<Id?>(
            stringResource(R.string.fatura_pagar_de),
            origens.map { it.id to it.nome },
            origem,
            { origem = it },
            TagsFaturas.ORIGEM,
        )
        TextoApoio(stringResource(R.string.fatura_pagar_ajuda))
        if (falha) TextoErro(stringResource(R.string.erro_gravacao))
    }
}
