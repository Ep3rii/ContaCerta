package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import kotlinx.datetime.number

/** Regra R2: receitas × despesas (sem transferências) de janeiro a dezembro. */
object GraficoMensal {
    private const val MESES = 12

    /**
     * Usa o ano do [periodo]; com "todos os anos", o ano mais recente com dados. Retorna `null` se não houver
     * nenhum lançamento para escolher o ano.
     */
    fun calcular(
        lancamentos: List<Lancamento>,
        periodo: Periodo,
    ): GraficoAno? {
        val ano = if (periodo.ano != 0) periodo.ano else lancamentos.maxOfOrNull { it.data.year } ?: return null
        val receitas = Array(MESES) { Money.ZERO }
        val despesas = Array(MESES) { Money.ZERO }
        for (l in lancamentos) {
            if (l.data.year != ano || l.ehTransferencia) continue
            val i = l.data.month.number - 1
            receitas[i] += l.entrada
            despesas[i] += l.saida
        }
        return GraficoAno(ano, (0 until MESES).map { TotalMes(it + 1, receitas[it], despesas[it]) })
    }
}
