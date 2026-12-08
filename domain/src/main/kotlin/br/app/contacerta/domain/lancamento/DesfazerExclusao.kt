package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.repo.LancamentoRepository

/** Desfaz uma exclusão recente (FR-003). */
class DesfazerExclusao(
    private val repo: LancamentoRepository,
) {
    /** Restaura [excluidos], devolvidos por [ExcluirLancamento]. */
    suspend operator fun invoke(excluidos: List<Lancamento>): Unit = repo.desfazerExclusao(excluidos)
}
