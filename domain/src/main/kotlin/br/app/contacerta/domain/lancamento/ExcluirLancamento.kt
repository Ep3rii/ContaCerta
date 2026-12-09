package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.repo.LancamentoRepository

/** Exclui um lançamento (os dois lados, se for transferência) e devolve o que foi excluído (FR-003). */
class ExcluirLancamento(
    private val repo: LancamentoRepository,
) {
    /** Exclui logicamente [id] (e o outro lado, se for transferência); numa parcela, também as do [escopo]. */
    suspend operator fun invoke(
        id: Id,
        escopo: EscopoParcela = EscopoParcela.SO_ESTA,
    ): List<Lancamento> {
        val l = repo.obter(id) ?: return emptyList()
        val parcelamento = l.parcelamentoId?.takeIf { escopo != EscopoParcela.SO_ESTA } ?: return repo.excluir(id)
        return Parcelamento.alvos(repo.obterParcelamento(parcelamento), l, escopo).flatMap { repo.excluir(it.id) }
    }
}
