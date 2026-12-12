package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import kotlinx.datetime.LocalDate

/** Marca de repetição gravada a partir do formulário: o dia do mês e o fim do prazo (specs 003 e 014). */
internal object MarcaDeRepeticao {
    /** Sem mudar a data, mantém o dia da repetição: em 28/02, quem repete no dia 31 continua no 31. */
    fun dia(
        form: FormularioLancamento,
        original: Lancamento?,
    ): Int? =
        if (form.repetir && PrazoRepeticao.ler(form.repetirMesesTexto) != PrazoRepeticao.Leitura.Meses(1)) {
            original?.repetirDia?.takeIf { original.data == form.data } ?: form.data?.day
        } else {
            null
        }

    /**
     * Dia, fim e série de uma transferência. Num mês de uma série, a marca fica como estava (spec 021); numa
     * transferência nova que repete, a série ganha um id novo.
     */
    fun daTransferencia(
        form: FormularioLancamento,
        originais: List<Lancamento>,
        novoId: () -> String,
    ): Triple<Int?, LocalDate?, Id?> {
        val daSerie = originais.firstOrNull()?.takeIf { it.serieId != null }
        return when {
            daSerie != null -> Triple(daSerie.repetirDia, daSerie.repetirAte, daSerie.serieId)
            else -> Triple(dia(form, originais.firstOrNull()), ate(form), if (originais.isEmpty() && form.repetir) novoId() else null)
        }
    }

    /** Fim da repetição "por N meses" (spec 014); um mês só não repete, e vazio repete sem fim. */
    fun ate(form: FormularioLancamento): LocalDate? {
        val meses = (PrazoRepeticao.ler(form.repetirMesesTexto) as? PrazoRepeticao.Leitura.Meses)?.quantidade?.takeIf { it > 1 }
        val data = form.data
        return if (form.repetir && data != null && meses != null) PrazoRepeticao.ate(data, meses) else null
    }
}
