package br.app.contacerta.ui.inicio

import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.ResultadoRegra
import br.app.contacerta.domain.model.Money
import br.app.contacerta.ui.lancamentos.ItemLancamento

/** Estado do Início (spec 003, US2). Os valores do mês são sempre do mês atual, e não do período global. */
data class InicioUiState(
    val carregando: Boolean = true,
    val saudacao: Saudacao = Saudacao.BOM_DIA,
    val mes: Periodo = Periodo.TODOS,
    val saldoTotal: Money = Money.ZERO,
    val contas: Int = 0,
    val receitas: Money = Money.ZERO,
    val despesas: Money = Money.ZERO,
    val regra: ResultadoRegra = ResultadoRegra(Money.ZERO, emptyList()),
    val ultimas: List<ItemLancamento> = emptyList(),
    /** Existe um arquivo de sincronização ligado a este aparelho. */
    val nuvemLigada: Boolean = false,
    /** A sincronização pede uma ação ou está parada há mais de 7 dias. */
    val avisoNuvem: Boolean = false,
    val erro: Boolean = false,
)
