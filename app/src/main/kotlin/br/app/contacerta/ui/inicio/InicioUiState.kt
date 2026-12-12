package br.app.contacerta.ui.inicio

import br.app.contacerta.domain.calc.FaturaParaPagar
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.ResultadoRegra
import br.app.contacerta.domain.model.Money
import br.app.contacerta.ui.lancamentos.ItemLancamento

/**
 * Estado do Início (spec 003, US2). [mes] é o mês de hoje (cabeçalho); receitas, despesas e regra são do [mesResumo],
 * que a pessoa pode trocar (spec 014, US2) sem mexer no período global.
 */
data class InicioUiState(
    val carregando: Boolean = true,
    val saudacao: Saudacao = Saudacao.BOM_DIA,
    val mes: Periodo = Periodo.TODOS,
    /** "Sexta-feira, 11 de dezembro": o topo mostra o dia de hoje, e o cartão, o mês do resumo. */
    val hojePorExtenso: String = "",
    /** Fatura fechada que vence em até 5 dias ou já venceu (spec 017, E3); `null` quando nada pede atenção. */
    val faturaParaPagar: FaturaParaPagar? = null,
    val mesResumo: Periodo = Periodo.TODOS,
    /** Anos com lançamentos, para a escolha de mês e ano. */
    val anos: List<Int> = emptyList(),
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
) {
    /** O resumo está no mês de hoje (sem o atalho "Voltar para o mês atual"). */
    val noMesAtual: Boolean get() = mesResumo == mes
}
