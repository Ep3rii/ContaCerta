package br.app.contacerta.ui.cadastros

import androidx.annotation.StringRes
import br.app.contacerta.R
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.TipoCategoria

/** Nome exibido do tipo de categoria. */
@StringRes
fun TipoCategoria.rotulo(): Int =
    when (this) {
        TipoCategoria.RECEITA -> R.string.tipo_categoria_receita
        TipoCategoria.DESPESA -> R.string.tipo_categoria_despesa
        TipoCategoria.TRANSFERENCIA -> R.string.tipo_categoria_transferencia
        TipoCategoria.AMBOS -> R.string.tipo_categoria_ambos
    }

/** Só despesas entram na regra 50/30/20. */
internal fun TipoCategoria.temRegra(): Boolean = this == TipoCategoria.DESPESA || this == TipoCategoria.AMBOS

/** Nome exibido da faixa da regra 50/30/20. */
@StringRes
fun FaixaRegra.rotulo(): Int =
    when (this) {
        FaixaRegra.NECESSIDADES -> R.string.faixa_necessidades
        FaixaRegra.DESEJOS -> R.string.faixa_desejos
        FaixaRegra.FUTURO -> R.string.faixa_futuro
        FaixaRegra.NENHUMA -> R.string.faixa_nenhuma
    }
