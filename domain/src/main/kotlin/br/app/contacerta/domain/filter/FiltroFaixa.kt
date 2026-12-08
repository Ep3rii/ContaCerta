package br.app.contacerta.domain.filter

import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Id

/** Despesas de uma [faixa] da regra 50/30/20 (spec 005, FR-004): os grupos gravados que pertencem a ela. */
data class FiltroFaixa(
    val faixa: FaixaRegra,
    val grupoIds: List<Id>,
) {
    companion object {
        /** Filtro da [faixa] com os [grupos] dela. */
        fun de(
            faixa: FaixaRegra,
            grupos: List<Grupo>,
        ): FiltroFaixa = FiltroFaixa(faixa, grupos.filter { it.faixa == faixa }.map { it.id })
    }
}
