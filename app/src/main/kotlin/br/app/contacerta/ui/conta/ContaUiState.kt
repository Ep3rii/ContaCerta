package br.app.contacerta.ui.conta

import br.app.contacerta.data.sync.ResultadoExclusao
import br.app.contacerta.data.sync.SessaoNuvem
import br.app.contacerta.data.sync.StatusSync

/** Estado da tela "Conta e sincronização". */
data class ContaUiState(
    val nuvemDisponivel: Boolean,
    val sessao: SessaoNuvem = SessaoNuvem.Carregando,
    val status: StatusSync = StatusSync(emAndamento = false, pendentes = 0, log = emptyList()),
    val excluindo: Boolean = false,
    val falhaExclusao: ResultadoExclusao? = null,
)
