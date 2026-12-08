package br.app.contacerta.data.db.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.RawQuery
import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
import br.app.contacerta.data.db.entity.LancamentoEntity
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.filter.CampoOrdenacao
import br.app.contacerta.domain.filter.FiltroLancamentos
import br.app.contacerta.domain.filter.Ordenacao
import kotlinx.coroutines.flow.Flow

/** Totais do rodapé calculados em SQL (centavos). */
data class TotaisLinha(
    val quantidade: Int,
    val entradas: Long,
    val saidas: Long,
)

/** Consultas da lista filtrada (regra F1). As consultas são montadas por [ConsultaSql]. */
@Dao
interface LancamentoFiltroDao {
    /** Página de lançamentos para o Paging 3, atualizada quando a tabela muda. */
    @RawQuery(observedEntities = [LancamentoEntity::class])
    fun paginar(consulta: SupportSQLiteQuery): PagingSource<Int, LancamentoEntity>

    /** Totais do rodapé (quantidade, entradas e saídas sem transferências). */
    @RawQuery(observedEntities = [LancamentoEntity::class])
    fun observarTotais(consulta: SupportSQLiteQuery): Flow<TotaisLinha>

    /** Lista curta, atualizada quando a tabela muda (últimas transações do Início). */
    @RawQuery(observedEntities = [LancamentoEntity::class])
    fun observarLista(consulta: SupportSQLiteQuery): Flow<List<LancamentoEntity>>

    /** Lista completa (usada em testes e na exportação da lista filtrada). */
    @RawQuery
    suspend fun listar(consulta: SupportSQLiteQuery): List<LancamentoEntity>
}

/**
 * Monta o SQL da regra F1 com os mesmos critérios de `FiltroLancamentos.aplicar`: período global, texto em
 * `descricao_norm` (LIKE com escape), conta, categoria, grupo, mês, intervalo de datas e a regra de mostrar
 * cada transferência em par uma única vez (o lado de saída ou, com filtro de conta, o lado daquela conta).
 */
object ConsultaSql {
    private const val ESCAPE = '\\'

    /** SELECT ordenado para a lista/paginação, com no máximo [limite] linhas, se informado. */
    fun lista(
        filtro: FiltroLancamentos,
        periodo: Periodo,
        ordenacao: Ordenacao,
        limite: Int? = null,
    ): SimpleSQLiteQuery {
        val (where, args) = condicoes(filtro, periodo)
        val sentido = if (ordenacao.crescente) "ASC" else "DESC"
        val ordem =
            when (ordenacao.campo) {
                CampoOrdenacao.DATA -> "data $sentido, created_at DESC"
                CampoOrdenacao.ENTRADA -> "entrada $sentido, data DESC, created_at DESC"
                CampoOrdenacao.SAIDA -> "saida $sentido, data DESC, created_at DESC"
            }
        val corte = limite?.let { " LIMIT $it" }.orEmpty()
        return SimpleSQLiteQuery("SELECT * FROM lancamentos WHERE $where ORDER BY $ordem$corte", args.toTypedArray())
    }

    /** Totais do rodapé com os mesmos critérios da lista (FR-012). */
    fun totais(
        filtro: FiltroLancamentos,
        periodo: Periodo,
    ): SimpleSQLiteQuery {
        val (where, args) = condicoes(filtro, periodo)
        return SimpleSQLiteQuery(
            "SELECT COUNT(*) AS quantidade, " +
                "COALESCE(SUM(CASE WHEN eh_transferencia = 0 THEN entrada ELSE 0 END), 0) AS entradas, " +
                "COALESCE(SUM(CASE WHEN eh_transferencia = 0 THEN saida ELSE 0 END), 0) AS saidas " +
                "FROM lancamentos WHERE $where",
            args.toTypedArray(),
        )
    }

    private fun condicoes(
        filtro: FiltroLancamentos,
        periodo: Periodo,
    ): Pair<String, List<Any>> {
        val c = mutableListOf("deleted_at IS NULL")
        val a = mutableListOf<Any>()
        periodo.intervalo()?.let {
            c += "data BETWEEN ? AND ?"
            a += it.start.toEpochDays().toInt()
            a += it.endInclusive.toEpochDays().toInt()
        }
        if (filtro.termo.isNotEmpty()) {
            c += "descricao_norm LIKE ? ESCAPE '$ESCAPE'"
            a += "%${escapar(filtro.termo)}%"
        }
        filtro.contaId?.let {
            c += "conta_id = ?"
            a += it
        }
        filtro.categoriaId?.let {
            c += "categoria_id = ?"
            a += it
        }
        filtro.grupoId?.let {
            c += "grupo_id = ?"
            a += it
        }
        filtro.mes?.let {
            c += "CAST(strftime('%m', data * 86400, 'unixepoch') AS INTEGER) = ?"
            a += it
        }
        filtro.dataInicial?.let {
            c += "data >= ?"
            a += it.toEpochDays().toInt()
        }
        filtro.dataFinal?.let {
            c += "data <= ?"
            a += it.toEpochDays().toInt()
        }
        if (filtro.contaId == null) c += "(transferencia_id IS NULL OR transf_saida > 0)"
        return c.joinToString(" AND ") to a
    }

    private fun escapar(termo: String): String =
        termo.replace("$ESCAPE", "$ESCAPE$ESCAPE").replace("%", "$ESCAPE%").replace("_", "${ESCAPE}_")
}
