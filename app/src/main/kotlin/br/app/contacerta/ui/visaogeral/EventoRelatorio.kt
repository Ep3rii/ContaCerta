package br.app.contacerta.ui.visaogeral

/** Resultado da exportação do relatório completo (spec 014, US4). */
sealed interface EventoRelatorio {
    /** Relatório salvo onde a pessoa escolheu. */
    data object Salvo : EventoRelatorio

    /** Não foi possível gerar ou gravar o relatório. */
    data object Falha : EventoRelatorio

    /** Arquivo pronto para o compartilhamento do Android. */
    data class Compartilhar(
        val uri: String,
        val tipoMime: String,
    ) : EventoRelatorio
}
