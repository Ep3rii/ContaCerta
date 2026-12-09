package br.app.contacerta.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Agregações em SQL (research R11) sobre lançamentos ativos, usando `eh_transferencia` materializado.
 * Datas são `epochDay`; o mês/ano sai de `strftime` sobre `data * 86400` segundos (UTC, sem fuso).
 * Os limites [inicio]/[fim] são inclusivos; para "todos", use [Int.MIN_VALUE]/[Int.MAX_VALUE].
 */
@Dao
interface ResumoDao {
    /**
     * Observa receitas, despesas, total transferido (centavos) e quantidade de lançamentos entre [inicio] e [fim] (epochDay).
     * Regras R1 e T2: transferências ficam fora de receitas/despesas; transferido = transf_entrada + entrada delas.
     */
    @Query(
        """
        SELECT
            COALESCE(SUM(CASE WHEN eh_transferencia = 0 THEN entrada ELSE 0 END), 0) AS receitas,
            COALESCE(SUM(CASE WHEN eh_transferencia = 0 THEN saida ELSE 0 END), 0) AS despesas,
            COALESCE(SUM(CASE WHEN eh_transferencia = 1 THEN transf_entrada + entrada ELSE 0 END), 0) AS transferido,
            COUNT(*) AS quantidade
        FROM lancamentos
        WHERE deleted_at IS NULL AND data BETWEEN :inicio AND :fim
        """,
    )
    fun observarResumo(
        inicio: Int,
        fim: Int,
    ): Flow<ResumoLinha>

    /** Observa receitas e despesas (centavos) de cada dia com lançamentos entre [inicio] e [fim] (epochDay), sem transferências. */
    @Query(
        """
        SELECT data, COALESCE(SUM(entrada), 0) AS receitas, COALESCE(SUM(saida), 0) AS despesas
        FROM lancamentos
        WHERE deleted_at IS NULL AND eh_transferencia = 0 AND data BETWEEN :inicio AND :fim
        GROUP BY data
        """,
    )
    fun observarDias(
        inicio: Int,
        fim: Int,
    ): Flow<List<DiaLinha>>

    /**
     * Observa o total de despesas (centavos) por categoria entre [inicio] e [fim] (epochDay), sem transferências.
     * Regra R3. Só entram lançamentos com `saida > 0`.
     */
    @Query(
        """
        SELECT categoria_id AS categoriaId, SUM(saida) AS valor
        FROM lancamentos
        WHERE deleted_at IS NULL AND eh_transferencia = 0 AND saida > 0 AND data BETWEEN :inicio AND :fim
        GROUP BY categoria_id
        """,
    )
    fun observarDespesasPorCategoria(
        inicio: Int,
        fim: Int,
    ): Flow<List<CategoriaLinha>>

    /** Observa os anos (UTC) que têm ao menos um lançamento ativo, do mais recente para o mais antigo. */
    @Query(
        """
        SELECT DISTINCT CAST(strftime('%Y', data * 86400, 'unixepoch') AS INTEGER) AS ano
        FROM lancamentos WHERE deleted_at IS NULL ORDER BY ano DESC
        """,
    )
    fun observarAnos(): Flow<List<Int>>

    /** Despesas por grupo entre [inicio] e [fim] (epochDay), sem transferências — base da regra M1. */
    @Query(
        """
        SELECT grupo_id AS id, SUM(saida) AS valor
        FROM lancamentos
        WHERE deleted_at IS NULL AND eh_transferencia = 0 AND saida > 0 AND data BETWEEN :inicio AND :fim
        GROUP BY grupo_id
        """,
    )
    fun observarDespesasPorGrupo(
        inicio: Int,
        fim: Int,
    ): Flow<List<TotalPorIdLinha>>

    /** Entradas menos saídas por transferência nas contas de Poupança e Investimento, entre [inicio] e [fim] (epochDay). */
    @Query(
        """
        SELECT COALESCE(SUM(l.transf_entrada + l.entrada - l.transf_saida - l.saida), 0)
        FROM lancamentos l JOIN contas c ON c.id = l.conta_id
        WHERE l.deleted_at IS NULL AND l.eh_transferencia = 1 AND c.tipo IN ('POUPANCA', 'INVESTIMENTO')
            AND l.data BETWEEN :inicio AND :fim
        """,
    )
    fun observarGuardado(
        inicio: Int,
        fim: Int,
    ): Flow<Long>

    /** Despesas da [categoriaId] por subcategoria (id nulo = sem subcategoria) — FR-021. */
    @Query(
        """
        SELECT subcategoria_id AS id, SUM(saida) AS valor
        FROM lancamentos
        WHERE deleted_at IS NULL AND eh_transferencia = 0 AND saida > 0 AND categoria_id = :categoriaId
            AND data BETWEEN :inicio AND :fim
        GROUP BY subcategoria_id
        """,
    )
    fun observarDespesasPorSubcategoria(
        categoriaId: String,
        inicio: Int,
        fim: Int,
    ): Flow<List<TotalPorIdLinha>>

    /** Despesas (centavos) por forma de transação entre [inicio] e [fim] (epochDay), sem transferências. */
    @Query(
        """
        SELECT forma AS id, SUM(saida) AS valor
        FROM lancamentos
        WHERE deleted_at IS NULL AND eh_transferencia = 0 AND saida > 0 AND data BETWEEN :inicio AND :fim
        GROUP BY forma
        """,
    )
    fun observarDespesasPorForma(
        inicio: Int,
        fim: Int,
    ): Flow<List<FormaLinha>>
}
