package br.app.contacerta.ui.lancamentos

import br.app.contacerta.domain.lancamento.CampoLancamento
import br.app.contacerta.domain.lancamento.EscopoParcela
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.FormaTransacao
import br.app.contacerta.domain.model.Modalidade
import br.app.contacerta.domain.model.TipoLancamento

/** Callbacks do formulário agrupados. */
data class AcoesForm(
    val onTipo: (TipoLancamento) -> Unit = {},
    val onData: (kotlinx.datetime.LocalDate) -> Unit = {},
    val onConta: (String) -> Unit = {},
    val onContaDestino: (String) -> Unit = {},
    val onDescricao: (String) -> Unit = {},
    val onCategoria: (String) -> Unit = {},
    val onSubcategoria: (String?) -> Unit = {},
    val onFaixa: (FaixaRegra) -> Unit = {},
    val onValor: (String) -> Unit = {},
    val onObservacao: (String) -> Unit = {},
    val onRepetir: (Boolean) -> Unit = {},
    val onForma: (FormaTransacao) -> Unit = {},
    val onModalidade: (Modalidade) -> Unit = {},
    /** Parcelas ou prazo da repetição em meses. */
    val onQuantidade: (CampoLancamento, String) -> Unit = { _, _ -> },
    val onEscopo: (EscopoParcela) -> Unit = {},
    val onCancelarEscopo: () -> Unit = {},
    val onSalvar: () -> Unit = {},
    val onVoltar: () -> Unit = {},
)
