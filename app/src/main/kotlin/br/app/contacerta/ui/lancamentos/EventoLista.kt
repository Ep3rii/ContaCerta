package br.app.contacerta.ui.lancamentos

import br.app.contacerta.domain.model.Lancamento

sealed interface EventoLista {
    data class Excluido(
        val excluidos: List<Lancamento>,
    ) : EventoLista

    /** Não foi possível excluir (ex.: armazenamento cheio). */
    data object FalhaExclusao : EventoLista

    /** Arquivo exportado e salvo onde o usuário escolheu (FR-024). */
    data class Exportado(
        val linhas: Int,
    ) : EventoLista

    /** Arquivo pronto para o compartilhamento do Android. */
    data class Compartilhar(
        val uri: String,
        val tipoMime: String,
    ) : EventoLista

    /** Não foi possível exportar. */
    data object FalhaExportacao : EventoLista
}
