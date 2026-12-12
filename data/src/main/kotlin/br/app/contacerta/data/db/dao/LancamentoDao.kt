package br.app.contacerta.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import br.app.contacerta.data.db.entity.LancamentoEntity
import kotlinx.coroutines.flow.Flow

/** Acesso à tabela `lancamentos`. Valores em centavos, `data` em epochDay; exclusão é lógica (`deleted_at`). */
@Dao
interface LancamentoDao {
    /** Observa os lançamentos não excluídos, do mais recente para o mais antigo (por `data` e depois `created_at`). */
    @Query("SELECT * FROM lancamentos WHERE deleted_at IS NULL ORDER BY data DESC, created_at DESC")
    fun observarAtivos(): Flow<List<LancamentoEntity>>

    /** Lançamentos ativos entre os dias [inicio] e [fim] (dias desde 1970), em ordem de data. */
    @Query("SELECT * FROM lancamentos WHERE deleted_at IS NULL AND data BETWEEN :inicio AND :fim ORDER BY data, created_at")
    fun observarEntre(
        inicio: Int,
        fim: Int,
    ): Flow<List<LancamentoEntity>>

    /** Repetições ativas, para o relatório acompanhar mudanças. */
    @Query("SELECT * FROM lancamentos WHERE repetir_dia IS NOT NULL AND deleted_at IS NULL")
    fun observarRepetindo(): Flow<List<LancamentoEntity>>

    /** Busca o lançamento pelo [id], inclusive se estiver excluído; `null` se não existir. */
    @Query("SELECT * FROM lancamentos WHERE id = :id")
    suspend fun obter(id: String): LancamentoEntity?

    /** Lista os lançamentos não excluídos que repetem todo mês. */
    @Query("SELECT * FROM lancamentos WHERE repetir_dia IS NOT NULL AND deleted_at IS NULL")
    suspend fun obterRepetindo(): List<LancamentoEntity>

    /** Meses da série de repetição [serieId] (spec 021), inclusive os excluídos. */
    @Query("SELECT * FROM lancamentos WHERE serie_id = :serieId")
    suspend fun obterPorSerie(serieId: String): List<LancamentoEntity>

    /** Lista as pernas (saída e entrada) da transferência [transferenciaId], inclusive as excluídas. */
    @Query("SELECT * FROM lancamentos WHERE transferencia_id = :transferenciaId")
    suspend fun obterPorTransferencia(transferenciaId: String): List<LancamentoEntity>

    /** Insere o [lancamento] ou substitui o existente com o mesmo id. */
    @Upsert
    suspend fun upsert(lancamento: LancamentoEntity)

    /** Insere ou substitui todos os [lancamentos] numa única operação (ex.: as duas pernas de uma transferência). */
    @Upsert
    suspend fun upsertTodos(lancamentos: List<LancamentoEntity>)

    /** Forma do lançamento ativo criado por último, entre os que têm forma. */
    @Query("SELECT forma FROM lancamentos WHERE deleted_at IS NULL AND forma IS NOT NULL ORDER BY created_at DESC LIMIT 1")
    suspend fun ultimaForma(): String?

    /** Parcelas ativas da compra [parcelamentoId], em ordem. */
    @Query("SELECT * FROM lancamentos WHERE parcelamento_id = :parcelamentoId AND deleted_at IS NULL ORDER BY parcela")
    suspend fun obterParcelamento(parcelamentoId: String): List<LancamentoEntity>
}
