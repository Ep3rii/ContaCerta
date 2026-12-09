package br.app.contacerta.ui.lancamentos

import androidx.annotation.StringRes
import br.app.contacerta.R
import br.app.contacerta.domain.model.FormaTransacao
import br.app.contacerta.domain.model.Modalidade

/** Nome exibido da forma de transação. */
@StringRes
fun FormaTransacao.rotulo(): Int =
    when (this) {
        FormaTransacao.PIX -> R.string.forma_pix
        FormaTransacao.DEBITO -> R.string.forma_debito
        FormaTransacao.CREDITO -> R.string.forma_credito
        FormaTransacao.BOLETO -> R.string.forma_boleto
    }

/** Nome da modalidade em cada forma: "na hora" é "à vista" no crédito e "único" no boleto, e o parcelado do boleto é o carnê. */
@StringRes
fun rotulo(
    forma: FormaTransacao,
    modalidade: Modalidade,
): Int =
    when (modalidade) {
        Modalidade.NA_HORA ->
            when (forma) {
                FormaTransacao.CREDITO -> R.string.modalidade_a_vista
                FormaTransacao.BOLETO -> R.string.modalidade_unico
                else -> R.string.modalidade_na_hora
            }
        Modalidade.PARCELADO -> if (forma == FormaTransacao.BOLETO) R.string.modalidade_carne else R.string.modalidade_parcelado
        Modalidade.AUTOMATICO -> R.string.modalidade_automatico
        Modalidade.AGENDADO -> R.string.modalidade_agendado
    }
