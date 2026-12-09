package br.app.contacerta.domain.repo

import br.app.contacerta.domain.calc.GraficoPeriodo
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.Resumo
import br.app.contacerta.domain.calc.TotalCategoria
import br.app.contacerta.domain.model.FormaTransacao
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Money
import kotlinx.coroutines.flow.Flow

/**
 * Indicadores agregados no banco (research R11): mesmas regras de `ResumoPeriodo`, `GraficoDoPeriodo` e
 * `RankingCategorias`, calculadas em SQL sobre `eh_transferencia` materializado.
 */
interface ResumoRepository {
    /** Receitas, despesas, resultado e total transferido do [periodo] (valores em centavos); transferências não entram no resultado. */
    fun observarResumo(periodo: Periodo): Flow<Resumo>

    /** Gráfico do [periodo], com barras por dia, semana, mês ou ano; `null` em "Todo o período" sem lançamentos. */
    fun observarGrafico(periodo: Periodo): Flow<GraficoPeriodo?>

    /** Total de despesas (centavos) por categoria no [periodo], sem contar transferências. */
    fun observarDespesasPorCategoria(periodo: Periodo): Flow<List<TotalCategoria>>

    /** Anos com lançamentos, do mais recente para o mais antigo. */
    fun observarAnosComDados(): Flow<List<Int>>

    /** Despesas (saídas não-transferência) por grupo no [periodo] — base da regra 50/30/20 (M1). */
    fun observarDespesasPorGrupo(periodo: Periodo): Flow<Map<Id, Money>>

    /** Dinheiro guardado em Poupança e Investimento no [periodo], em centavos (mesma conta de `DinheiroGuardado`). */
    fun observarGuardado(periodo: Periodo): Flow<Money>

    /** Despesas da [categoriaId] no [periodo] por subcategoria; chave nula = sem subcategoria (FR-021). */
    fun observarDespesasPorSubcategoria(
        periodo: Periodo,
        categoriaId: Id,
    ): Flow<Map<Id?, Money>>

    /** Despesas do [periodo] por forma de transação; a chave nula junta as sem forma. */
    fun observarDespesasPorForma(periodo: Periodo): Flow<Map<FormaTransacao?, Money>>
}
