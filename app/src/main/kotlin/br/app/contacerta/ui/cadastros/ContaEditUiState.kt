package br.app.contacerta.ui.cadastros

import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.domain.seed.ListaSugerida
import br.app.contacerta.ui.contas.PALETA_CONTAS
import kotlinx.coroutines.flow.first

/** Estado do formulário de conta (FR-013). */
data class ContaEditUiState(
    val carregando: Boolean = true,
    val novo: Boolean = true,
    val nome: String = "",
    val tipo: TipoConta = TipoConta.CORRENTE,
    val saldoTexto: String = "",
    val cor: Int = PALETA_CONTAS.first(),
    val icone: String = ListaSugerida.iconePara(TipoConta.CORRENTE),
    val arquivada: Boolean = false,
    /** Só no cartão de crédito: dias em que a fatura fecha e vence. */
    val fechamentoTexto: String = "",
    val vencimentoTexto: String = "",
    val erros: Set<ErroConta> = emptySet(),
    val excluindo: PedidoExclusao? = null,
)
