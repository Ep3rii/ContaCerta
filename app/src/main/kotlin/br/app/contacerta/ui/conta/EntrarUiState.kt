package br.app.contacerta.ui.conta

import br.app.contacerta.data.sync.ErroAuth

/** Estado da tela de login. */
data class EntrarUiState(
    val etapa: EtapaEntrar = EtapaEntrar.EMAIL,
    val email: String = "",
    val codigo: String = "",
    val ocupado: Boolean = false,
    val erro: ErroAuth? = null,
    val segundosReenvio: Int = 0,
    val concluido: Boolean = false,
    val googleDisponivel: Boolean = false,
)
