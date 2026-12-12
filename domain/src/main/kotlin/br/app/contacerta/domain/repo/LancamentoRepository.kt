package br.app.contacerta.domain.repo

import br.app.contacerta.domain.model.FormaTransacao
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import kotlinx.coroutines.flow.Flow

/** Acesso aos lançamentos. Toda gravação marca o registro como pendente de sincronização. */
interface LancamentoRepository {
    /** Lançamentos ativos (não excluídos), mais recentes primeiro. */
    fun observarTodos(): Flow<List<Lancamento>>

    /** Lançamento com o [id] informado, ou `null` se não existir. */
    suspend fun obter(id: Id): Lancamento?

    /** Grava (cria ou atualiza) um lançamento simples de entrada ou saída. */
    suspend fun salvar(lancamento: Lancamento)

    /**
     * Grava os dois lados de uma transferência em uma única transação (FR-001a).
     * Os dois devem ter o mesmo `transferenciaId`.
     */
    suspend fun salvarTransferencia(
        saida: Lancamento,
        entrada: Lancamento,
    )

    /**
     * Em uma única transação, exclui logicamente [excluirIds] e grava [novos]. Usado quando a edição troca
     * o tipo (simples ↔ transferência): se a gravação falhar, nada muda (edge case "armazenamento cheio").
     */
    suspend fun substituir(
        excluirIds: List<Id>,
        novos: List<Lancamento>,
    )

    /** Os dois lados da transferência [transferenciaId], se existirem. */
    suspend fun obterTransferencia(transferenciaId: Id): List<Lancamento>

    /** Lançamentos ativos da série de repetição [serieId], em qualquer ordem (spec 021). */
    suspend fun obterSerie(serieId: Id): List<Lancamento>

    /** Lançamentos ativos que repetem todo mês (os dois lados, numa transferência). */
    suspend fun obterRepetindo(): List<Lancamento>

    /**
     * Em uma única transação, tira a marca de repetição de [origens] e grava [copias]. Se uma origem já não repete
     * ou uma cópia já existiu (mesmo excluída), não grava as cópias e retorna `false`.
     */
    suspend fun avancarRepeticao(
        origens: List<Id>,
        copias: List<Lancamento>,
    ): Boolean

    /** Exclusão lógica; numa transferência, exclui os dois lados. Retorna os registros excluídos. */
    suspend fun excluir(id: Id): List<Lancamento>

    /**
     * Desfaz uma exclusão (FR-003). Se o registro ainda não foi enviado à nuvem, é reativado; se já foi,
     * é recriado com novo id (contracts/sync-protocol.md).
     */
    suspend fun desfazerExclusao(excluidos: List<Lancamento>)

    /** Forma de transação do lançamento criado por último, para preencher o próximo (spec 006, FR-002). */
    suspend fun ultimaForma(): FormaTransacao? = null

    /** Parcelas da compra [parcelamentoId] que não foram excluídas. */
    suspend fun obterParcelamento(parcelamentoId: Id): List<Lancamento>
}
