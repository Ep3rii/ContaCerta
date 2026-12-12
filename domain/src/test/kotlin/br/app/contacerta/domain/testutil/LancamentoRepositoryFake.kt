package br.app.contacerta.domain.testutil

import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.repo.FalhaDeGravacaoException
import br.app.contacerta.domain.repo.LancamentoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Repositório em memória para testes de casos de uso. */
class LancamentoRepositoryFake : LancamentoRepository {
    val ativos = MutableStateFlow<Map<Id, Lancamento>>(emptyMap())
    var falharGravacao = false

    override fun observarTodos(): Flow<List<Lancamento>> = ativos.map { it.values.sortedByDescending { l -> l.data } }

    override suspend fun obter(id: Id): Lancamento? = ativos.value[id]

    override suspend fun salvar(lancamento: Lancamento) {
        if (falharGravacao) throw FalhaDeGravacaoException(IllegalStateException("disco cheio"))
        ativos.value = ativos.value + (lancamento.id to lancamento)
    }

    override suspend fun salvarTransferencia(
        saida: Lancamento,
        entrada: Lancamento,
    ) {
        if (falharGravacao) throw FalhaDeGravacaoException(IllegalStateException("disco cheio"))
        ativos.value = ativos.value + (saida.id to saida) + (entrada.id to entrada)
    }

    override suspend fun substituir(
        excluirIds: List<Id>,
        novos: List<Lancamento>,
    ) {
        if (falharGravacao) throw FalhaDeGravacaoException(IllegalStateException("disco cheio"))
        ativos.value = ativos.value - excluirIds.toSet() + novos.associateBy { it.id }
    }

    override suspend fun obterTransferencia(transferenciaId: Id): List<Lancamento> =
        ativos.value.values.filter { it.transferenciaId == transferenciaId }

    override suspend fun excluir(id: Id): List<Lancamento> {
        val l = ativos.value[id] ?: return emptyList()
        val alvo = l.transferenciaId?.let { obterTransferencia(it) } ?: listOf(l)
        ativos.value = ativos.value - alvo.map { it.id }.toSet()
        return alvo
    }

    override suspend fun desfazerExclusao(excluidos: List<Lancamento>) {
        ativos.value = ativos.value + excluidos.associateBy { it.id }
    }

    override suspend fun obterSerie(serieId: Id): List<Lancamento> = ativos.value.values.filter { it.serieId == serieId }

    override suspend fun obterRepetindo() = ativos.value.values.filter { it.repetirDia != null }

    override suspend fun avancarRepeticao(
        origens: List<Id>,
        copias: List<Lancamento>,
    ): Boolean {
        val repetiam = origens.all { ativos.value[it]?.repetirDia != null }
        val novas = copias.none { it.id in ativos.value }
        ativos.value += origens.mapNotNull { ativos.value[it] }.associate { it.id to it.copy(repetirDia = null) }
        if (repetiam && novas) ativos.value += copias.associateBy { it.id }
        return repetiam && novas
    }

    override suspend fun obterParcelamento(parcelamentoId: Id): List<Lancamento> =
        ativos.value.values.filter { it.parcelamentoId == parcelamentoId }.sortedBy { it.parcela }
}
