package br.app.contacerta.data.repo

import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.domain.calc.GraficoAno
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.Resumo
import br.app.contacerta.domain.calc.TotalCategoria
import br.app.contacerta.domain.calc.TotalMes
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.repo.ResumoRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/** Indicadores do período calculados em SQL (research R11); mesmas regras do domínio (R1, R2, R3, T2). */
class ResumoRepositoryImpl(
    private val db: ContaCertaDatabase,
) : ResumoRepository {
    private val dao get() = db.resumoDao()

    override fun observarResumo(periodo: Periodo): Flow<Resumo> {
        val (ini, fim) = limites(periodo)
        return dao.observarResumo(ini, fim).map {
            Resumo(Money(it.receitas), Money(it.despesas), Money(it.receitas - it.despesas), Money(it.transferido), it.quantidade)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observarGraficoMensal(periodo: Periodo): Flow<GraficoAno?> {
        val anoFlow = if (periodo.ano != 0) flowOf(periodo.ano) else dao.observarAnos().map { it.firstOrNull() }
        return anoFlow.flatMapLatest { ano ->
            if (ano == null) {
                flowOf(null)
            } else {
                val (ini, fim) = limites(Periodo(0, ano))
                dao.observarMeses(ini, fim).map { linhas ->
                    val porMes = linhas.associateBy { it.mes }
                    GraficoAno(
                        ano,
                        (1..MESES).map { m ->
                            val l = porMes[m]
                            TotalMes(m, Money(l?.receitas ?: 0), Money(l?.despesas ?: 0))
                        },
                    )
                }
            }
        }
    }

    override fun observarDespesasPorCategoria(periodo: Periodo): Flow<List<TotalCategoria>> {
        val (ini, fim) = limites(periodo)
        return combine(dao.observarDespesasPorCategoria(ini, fim), db.categoriaDao().observarTodas()) { linhas, categorias ->
            val nomes = categorias.associate { it.id to it.nome }
            linhas
                .map { TotalCategoria(it.categoriaId, nomes[it.categoriaId] ?: it.categoriaId, Money(it.valor)) }
                .sortedWith(compareByDescending<TotalCategoria> { it.valor }.thenBy { it.nome })
        }
    }

    override fun observarAnosComDados(): Flow<List<Int>> = dao.observarAnos()

    override fun observarDespesasPorGrupo(periodo: Periodo): Flow<Map<Id, Money>> {
        val (ini, fim) = limites(periodo)
        return dao.observarDespesasPorGrupo(ini, fim).map { l ->
            l.associate {
                requireNotNull(it.id) {
                    "Total por grupo sem id: esperado grupo_id preenchido"
                } to Money(it.valor)
            }
        }
    }

    override fun observarGuardado(periodo: Periodo): Flow<Money> {
        val (ini, fim) = limites(periodo)
        return dao.observarGuardado(ini, fim).map(::Money)
    }

    override fun observarDespesasPorSubcategoria(
        periodo: Periodo,
        categoriaId: Id,
    ): Flow<Map<Id?, Money>> {
        val (ini, fim) = limites(periodo)
        return dao.observarDespesasPorSubcategoria(categoriaId, ini, fim).map { l -> l.associate { it.id to Money(it.valor) } }
    }

    private fun limites(periodo: Periodo): Pair<Int, Int> {
        val intervalo = periodo.intervalo() ?: return Int.MIN_VALUE to Int.MAX_VALUE
        return intervalo.start.dia() to intervalo.endInclusive.dia()
    }

    private fun LocalDate.dia(): Int = toEpochDays().toInt()

    private companion object {
        const val MESES = 12
    }
}
