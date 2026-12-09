package br.app.contacerta.testutil

import br.app.contacerta.domain.calc.DinheiroGuardado
import br.app.contacerta.domain.calc.GraficoDoPeriodo
import br.app.contacerta.domain.calc.GraficoPeriodo
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.RankingCategorias
import br.app.contacerta.domain.calc.Resumo
import br.app.contacerta.domain.calc.ResumoPeriodo
import br.app.contacerta.domain.calc.TotalCategoria
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.repo.ResumoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/** Resumos calculados pelo domínio sobre o repositório falso (mesmas regras do SQL — research R11). */
class ResumoRepositoryFake(
    private val lancamentos: LancamentoRepositoryFake,
    private val cadastros: CadastroRepositoryFake,
    private val falhar: Boolean = false,
) : ResumoRepository {
    override fun observarResumo(periodo: Periodo): Flow<Resumo> =
        lancamentos.observarTodos().map {
            if (falhar) throw android.database.sqlite.SQLiteException("falha simulada")
            ResumoPeriodo.calcular(it, periodo)
        }

    override fun observarGrafico(periodo: Periodo): Flow<GraficoPeriodo?> =
        lancamentos.observarTodos().map { GraficoDoPeriodo.deLancamentos(it, periodo) }

    override fun observarDespesasPorCategoria(periodo: Periodo): Flow<List<TotalCategoria>> =
        combine(lancamentos.observarTodos(), cadastros.categorias) { l, c -> RankingCategorias.despesasPorCategoria(l, periodo, c) }

    override fun observarAnosComDados(): Flow<List<Int>> =
        lancamentos.observarTodos().map { l -> l.map { it.data.year }.distinct().sortedDescending() }

    override fun observarDespesasPorGrupo(periodo: Periodo): Flow<Map<Id, br.app.contacerta.domain.model.Money>> =
        lancamentos.observarTodos().map { br.app.contacerta.domain.calc.Regra503020.despesasPorGrupo(it, periodo) }

    override fun observarGuardado(periodo: Periodo): Flow<br.app.contacerta.domain.model.Money> =
        combine(lancamentos.observarTodos(), cadastros.contas) { l, c -> DinheiroGuardado.calcular(l, periodo, c) }

    override fun observarDespesasPorSubcategoria(
        periodo: Periodo,
        categoriaId: Id,
    ): Flow<Map<Id?, br.app.contacerta.domain.model.Money>> =
        lancamentos.observarTodos().map { br.app.contacerta.domain.calc.DetalheCategoria.despesasPorSubcategoria(it, periodo, categoriaId) }

    override fun observarDespesasPorForma(
        periodo: Periodo,
    ): Flow<Map<br.app.contacerta.domain.model.FormaTransacao?, br.app.contacerta.domain.model.Money>> =
        lancamentos.observarTodos().map { br.app.contacerta.domain.calc.DespesasPorForma.calcular(it, periodo) }
}
