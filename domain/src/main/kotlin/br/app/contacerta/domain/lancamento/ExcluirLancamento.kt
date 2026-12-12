package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.repo.LancamentoRepository

/** Exclui um lançamento (os dois lados, se for transferência) e devolve o que foi excluído (FR-003). */
class ExcluirLancamento(
    private val repo: LancamentoRepository,
) {
    /**
     * Exclui logicamente [id] (e o outro lado, se for transferência); numa parcela ou num mês de uma série de repetição
     * (spec 021), também os do [escopo]. Na série, "esta e as próximas" encerra a repetição.
     */
    suspend operator fun invoke(
        id: Id,
        escopo: EscopoParcela = EscopoParcela.SO_ESTA,
    ): List<Lancamento> {
        val l = repo.obter(id) ?: return emptyList()
        l.parcelamentoId?.takeIf { escopo != EscopoParcela.SO_ESTA }?.let { parcelamento ->
            return Parcelamento.alvos(repo.obterParcelamento(parcelamento), l, escopo).flatMap { repo.excluir(it.id) }
        }
        val serie = l.serieId ?: return repo.excluir(id)
        return when (escopo) {
            EscopoParcela.SO_ESTA -> soEste(l)
            EscopoParcela.PROXIMAS -> excluirTodos(repo.obterSerie(serie).filter { it.data >= l.data })
            EscopoParcela.TODAS -> excluirTodos(repo.obterSerie(serie))
        }
    }

    /** Um mês só. Se ele é o mais recente de uma série sem fim, a série anda um mês antes, para não parar. */
    private suspend fun soEste(l: Lancamento): List<Lancamento> {
        if (l.repetirDia != null) {
            val lados = l.transferenciaId?.let { repo.obterTransferencia(it) } ?: listOf(l)
            GerarRepeticoes(repo).estenderUmMes(lados)
        }
        return repo.excluir(l.id)
    }

    /** Exclui [membros], uma vez por transferência (excluir um lado já leva o outro). */
    private suspend fun excluirTodos(membros: List<Lancamento>): List<Lancamento> =
        membros.distinctBy { it.transferenciaId ?: it.id }.flatMap { repo.excluir(it.id) }
}
