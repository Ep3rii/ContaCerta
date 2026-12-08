package br.app.contacerta.data.sync

/** Estado da sessão na nuvem. */
sealed interface SessaoNuvem {
    /** Lendo a sessão salva. */
    data object Carregando : SessaoNuvem

    /** Sem conta: o app funciona só no aparelho. */
    data object Desconectado : SessaoNuvem

    /** Conta ativa; [email] é exibido só na tela "Conta e sincronização". */
    data class Conectado(
        val userId: String,
        val email: String?,
    ) : SessaoNuvem
}
