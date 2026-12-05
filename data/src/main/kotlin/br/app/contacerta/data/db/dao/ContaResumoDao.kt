package br.app.contacerta.data.db.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Movimento de uma conta no período (regra C1), em centavos. */
data class ResumoContaLinha(
    @ColumnInfo(name = "conta_id") val contaId: String,
    val entradas: Long,
    val saidas: Long,
    val recebidas: Long,
    val enviadas: Long,
    val quantidade: Int,
)

/** Saldo atual de uma conta (regra S1), em centavos, já com o saldo inicial. */
data class SaldoContaLinha(
    val id: String,
    val saldo: Long,
)

/** Consultas por conta (US5, FR-018), com as mesmas regras de `ResumoPorConta` e `SaldoConta`. */
@Dao
interface ContaResumoDao {
    /** Movimento por conta no intervalo de datas (epochDay), com transferências pela regra T2. */
    @Query(
        """
        SELECT conta_id,
            COALESCE(SUM(CASE WHEN eh_transferencia = 0 THEN entrada ELSE 0 END), 0) AS entradas,
            COALESCE(SUM(CASE WHEN eh_transferencia = 0 THEN saida ELSE 0 END), 0) AS saidas,
            COALESCE(SUM(CASE WHEN eh_transferencia = 1 THEN transf_entrada + entrada ELSE 0 END), 0) AS recebidas,
            COALESCE(SUM(CASE WHEN eh_transferencia = 1 THEN transf_saida + saida ELSE 0 END), 0) AS enviadas,
            COUNT(*) AS quantidade
        FROM lancamentos
        WHERE deleted_at IS NULL AND data BETWEEN :inicio AND :fim
        GROUP BY conta_id
        """,
    )
    fun observarResumoPorConta(
        inicio: Int,
        fim: Int,
    ): Flow<List<ResumoContaLinha>>

    /** Saldo atual de cada conta não excluída: saldo inicial + movimento até [hoje] (epochDay), inclusive. */
    @Query(
        """
        SELECT c.id AS id, c.saldo_inicial + COALESCE((
            SELECT SUM(l.entrada - l.saida + l.transf_entrada - l.transf_saida)
            FROM lancamentos l
            WHERE l.conta_id = c.id AND l.deleted_at IS NULL AND l.data <= :hoje
        ), 0) AS saldo
        FROM contas c
        WHERE c.deleted_at IS NULL
        """,
    )
    fun observarSaldos(hoje: Int): Flow<List<SaldoContaLinha>>
}
