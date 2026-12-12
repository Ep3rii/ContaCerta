package br.app.contacerta.ui.periodo

import br.app.contacerta.di.Hoje
import br.app.contacerta.domain.calc.ModoPeriodo
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.SeletorPeriodo
import br.app.contacerta.domain.repo.PreferenciasRepository
import br.app.contacerta.domain.repo.ResumoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Período global compartilhado por todas as telas, Início incluído (FR-006, US2-6; spec 019), salvo nas preferências
 * do aparelho; ao abrir o app, volta ao mês de hoje. Aplica a regra P1 ao escolher mês/ano e ao ler valores salvos.
 */
@Singleton
class ControlePeriodo
    @Inject
    constructor(
        private val preferencias: PreferenciasRepository,
        private val resumos: ResumoRepository,
        private val hoje: Hoje,
    ) {
        /**
         * Último período conhecido, para as telas já começarem nele (spec 021, R1): antes, elas abriam em "Tudo" enquanto
         * carregavam, e a faixa de períodos deslizava até o mês.
         */
        @Volatile
        var ultimo: Periodo = hoje.data().let { Periodo(it.month.number, it.year) }
            private set

        val estado: Flow<EstadoPeriodo> =
            combine(preferencias.preferencias, resumos.observarAnosComDados()) { p, anos ->
                EstadoPeriodo(
                    SeletorPeriodo.sanear(p.periodoMes, p.periodoAno, anos, hoje.data().year, p.periodoInicio, p.periodoFim),
                    anos,
                )
            }.distinctUntilChanged().onEach { ultimo = it.periodo }

        suspend fun escolherMes(mes: Int) {
            val atual = estado.first()
            salvar(SeletorPeriodo.escolherMes(atual.periodo, mes, atual.anos, hoje.data().year))
        }

        suspend fun escolherAno(ano: Int) {
            salvar(SeletorPeriodo.escolherAno(estado.first().periodo, ano))
        }

        /** Muda entre semana, mês, ano e tudo (spec 003). */
        suspend fun escolherModo(modo: ModoPeriodo): Unit = salvar(SeletorPeriodo.comModo(estado.first().periodo, modo, hoje.data()))

        /** Passa a usar as datas escolhidas (spec 003). */
        suspend fun escolherDatas(
            inicio: LocalDate,
            fim: LocalDate,
        ): Unit = salvar(Periodo.entre(inicio, fim))

        /** Avança ou volta [passos] períodos (spec 003). */
        suspend fun mover(passos: Int): Unit = salvar(SeletorPeriodo.mover(estado.first().periodo, passos))

        /** Passa o período para o mês de [mes], como no Início (spec 019, O3). */
        suspend fun usarMes(mes: Periodo): Unit = salvar(Periodo(mes.mes, mes.ano))

        /** Ao abrir o app, o período volta ao mês de hoje (spec 019, O3). */
        suspend fun voltarAoMesAtual(): Unit = hoje.data().let { salvar(Periodo(it.month.number, it.year)) }

        private suspend fun salvar(p: Periodo) {
            ultimo = p
            preferencias.atualizar { it.copy(periodoMes = p.mes, periodoAno = p.ano, periodoInicio = p.inicio, periodoFim = p.fim) }
        }
    }
