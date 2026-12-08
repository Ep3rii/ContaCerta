package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.repo.LancamentoRepository

/** Exclui um lançamento (os dois lados, se for transferência) e devolve o que foi excluído (FR-003). */
class ExcluirLancamento(
    private val repo: LancamentoRepository,
) {
    /** Exclui logicamente [id] (e o outro lado, se for transferência). */
    suspend operator fun invoke(id: Id): List<Lancamento> = repo.excluir(id)
}
