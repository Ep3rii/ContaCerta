package br.app.contacerta.data.repo

import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.domain.calc.GraficoDoPeriodo
import br.app.contacerta.domain.calc.GraficoPeriodo
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.Resumo
import br.app.contacerta.domain.calc.TotalCategoria
import br.app.contacerta.domain.calc.TotalDia
import br.app.contacerta.domain.model.FormaTransacao
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.repo.ResumoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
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

    override fun observarGrafico(periodo: Periodo): Flow<GraficoPeriodo?> {
        val (ini, fim) = limites(periodo)
        return dao.observarDias(ini, fim).map { linhas ->
            val dias = linhas.map { TotalDia(LocalDate.fromEpochDays(it.data), Money(it.receitas), Money(it.despesas)) }
            GraficoDoPeriodo.calcular(dias, periodo)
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

    override fun observarDespesasPorForma(periodo: Periodo): Flow<Map<FormaTransacao?, Money>> {
        val (ini, fim) = limites(periodo)
        return dao.observarDespesasPorForma(ini, fim).map { linhas ->
            linhas.associate { l -> FormaTransacao.entries.firstOrNull { it.name == l.id } to Money(l.valor) }
        }
    }

    private fun limites(periodo: Periodo): Pair<Int, Int> {
        val intervalo = periodo.intervalo() ?: return Int.MIN_VALUE to Int.MAX_VALUE
        return intervalo.start.dia() to intervalo.endInclusive.dia()
    }

    private fun LocalDate.dia(): Int = toEpochDays().toInt()
}
