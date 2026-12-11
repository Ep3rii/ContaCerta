package br.app.contacerta.ui.visaogeral

import br.app.contacerta.di.Hoje
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.Regra503020
import br.app.contacerta.domain.calc.ResultadoRegra
import br.app.contacerta.domain.calc.SeletorPeriodo
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.relatorio.DadosRelatorio
import br.app.contacerta.domain.relatorio.MontarRelatorio
import br.app.contacerta.domain.relatorio.RelatorioDoPeriodo
import br.app.contacerta.domain.repo.CadastroRepository
import br.app.contacerta.domain.repo.ConfigRepository
import br.app.contacerta.domain.repo.RelatorioRepository
import br.app.contacerta.domain.repo.ResumoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject

/** Junta o que o relatório completo e a regra 50/30/20 do período precisam (spec 014, US3 e US4). */
class FontesRelatorio
    @Inject
    constructor(
        private val relatorios: RelatorioRepository,
        private val resumos: ResumoRepository,
        private val cadastros: CadastroRepository,
        private val config: ConfigRepository,
        private val hoje: Hoje,
    ) {
        /** Relatório do [periodo], recalculado quando os lançamentos ou os cadastros mudam. */
        fun observar(periodo: Periodo): Flow<RelatorioDoPeriodo> {
            val dia = hoje.data()
            val anterior: Flow<List<Lancamento>?> =
                SeletorPeriodo.anterior(periodo)?.let { relatorios.observarDoPeriodo(it) } ?: flowOf(null)
            val listas =
                combine(
                    relatorios.observarDoPeriodo(periodo),
                    anterior,
                    relatorios.observarDepoisDe(dia),
                    relatorios.observarRepetindo(),
                ) { atual, antes, futuros, repetindo -> Listas(atual, antes, futuros, repetindo) }
            return combine(listas, cadastros.observarContas(), cadastros.observarCategorias()) { l, contas, categorias ->
                MontarRelatorio.montar(
                    DadosRelatorio(
                        periodo,
                        dia,
                        l.atual,
                        l.anteriores,
                        l.futuros,
                        l.repetindo,
                        contas.associate { it.id to it.nome },
                        categorias.associate { it.id to it.nome },
                    ),
                )
            }
        }

        /** Regra 50/30/20 do [periodo], com as metas e os nomes das faixas escolhidos. */
        fun observarRegra(periodo: Periodo): Flow<ResultadoRegra> =
            combine(
                resumos.observarResumo(periodo),
                resumos.observarDespesasPorGrupo(periodo),
                resumos.observarGuardado(periodo),
                cadastros.observarGrupos(),
                config.observar(),
            ) { resumo, porGrupo, guardado, grupos, metas -> Regra503020.calcular(resumo.receitas, porGrupo, grupos, metas, guardado) }

        private data class Listas(
            val atual: List<Lancamento>,
            val anteriores: List<Lancamento>?,
            val futuros: List<Lancamento>,
            val repetindo: List<Lancamento>,
        )
    }
