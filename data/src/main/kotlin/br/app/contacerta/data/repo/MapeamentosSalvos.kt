package br.app.contacerta.data.repo

import br.app.contacerta.domain.importacao.MapeamentoManual

/**
 * Ajustes de colunas guardados neste aparelho (spec 010), pela assinatura dos títulos das colunas: a próxima planilha
 * com as mesmas colunas é lida sem perguntar.
 */
interface MapeamentosSalvos {
    /** Ajuste guardado para a [assinatura], ou `null`. */
    suspend fun obter(assinatura: String): MapeamentoManual?

    /** Guarda o [mapeamento] para a [assinatura], trocando o anterior. */
    suspend fun salvar(
        assinatura: String,
        mapeamento: MapeamentoManual,
    )
}
