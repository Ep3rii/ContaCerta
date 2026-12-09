package br.app.contacerta.ui.inicio

import br.app.contacerta.domain.model.TipoLancamento

/** Identificadores do Início para testes de UI. */
object TagsInicio {
    const val MENU = "inicio_menu"
    const val AVISO_NUVEM = "inicio_aviso_nuvem"
    const val NUVEM = "inicio_nuvem"
    const val VER_TODAS = "inicio_ver_todas"

    fun acao(tipo: TipoLancamento): String = "inicio_acao_${tipo.name}"
}
