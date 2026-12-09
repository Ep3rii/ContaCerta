package br.app.contacerta.ui.sincronizacao

import androidx.annotation.StringRes
import br.app.contacerta.R

/** Situação da sincronização ligada (spec 002, US3-1). */
enum class SituacaoSincronizacao(
    @StringRes val texto: Int,
) {
    SINCRONIZANDO(R.string.sync_situacao_sincronizando),
    ERRO(R.string.sync_situacao_erro),
    PENDENTE(R.string.sync_situacao_pendente),
    SINCRONIZADO(R.string.sync_situacao_sincronizado),
}
