package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.FormaTransacao
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Modalidade
import br.app.contacerta.domain.model.TipoLancamento
import kotlinx.datetime.LocalDate

/**
 * Dados digitados no formulário. [tipo] é `ENTRADA`, `SAIDA` ou `TRANSFERENCIA`; numa transferência,
 * [contaId] é a origem e [contaDestinoId] o destino. O valor fica como texto até ser validado.
 */
data class FormularioLancamento(
    val tipo: TipoLancamento = TipoLancamento.SAIDA,
    val data: LocalDate? = null,
    val contaId: Id? = null,
    val contaDestinoId: Id? = null,
    val descricao: String = "",
    val categoriaId: Id? = null,
    val subcategoriaId: Id? = null,
    val grupoId: Id? = null,
    val valorTexto: String = "",
    val observacao: String = "",
    val repetir: Boolean = false,
    /** "Por quantos meses" a repetição vai (spec 014); vazio repete sem fim. */
    val repetirMesesTexto: String = "",
    /** Forma de transação e como foi usada (spec 006); `null` num lançamento antigo, até a pessoa escolher. */
    val forma: FormaTransacao? = null,
    val modalidade: Modalidade? = null,
    /** Quantas parcelas, numa compra parcelada nova. */
    val parcelasTexto: String = "",
    /** Ao editar uma parcela: qual é ela e de quantas. */
    val parcela: Int? = null,
    val parcelas: Int? = null,
    /** Ao editar um lançamento de uma série de repetição (spec 021): salvar pergunta se vale só para ele. */
    val emSerie: Boolean = false,
) {
    /** Parcela ou mês de uma repetição (spec 021): salvar pergunta até onde vale a mudança. */
    val perguntaAlcance: Boolean get() = parcela != null || (emSerie && tipo != TipoLancamento.TRANSFERENCIA)

    /** `true` se este formulário cria uma compra parcelada nova. */
    val criaParcelas: Boolean get() = tipo == TipoLancamento.SAIDA && modalidade == Modalidade.PARCELADO && parcela == null

    /** Modalidades que a forma aceita neste tipo: só a saída pode ser parcelada. */
    fun modalidadesPermitidas(): List<Modalidade> =
        forma?.modalidades.orEmpty().filter { it != Modalidade.PARCELADO || tipo == TipoLancamento.SAIDA }

    /** Troca a forma; a modalidade continua se a nova forma a aceitar e, senão, volta para "na hora". */
    fun comForma(nova: FormaTransacao): FormularioLancamento {
        val com = copy(forma = nova)
        return com.copy(modalidade = modalidade?.takeIf { it in com.modalidadesPermitidas() } ?: Modalidade.NA_HORA)
    }

    /** Parcelas ([CampoLancamento.PARCELAS]) ou prazo da repetição em meses ([CampoLancamento.REPETIR_MESES]). */
    fun comQuantidade(
        campo: CampoLancamento,
        texto: String,
    ): FormularioLancamento = if (campo == CampoLancamento.PARCELAS) copy(parcelasTexto = texto) else copy(repetirMesesTexto = texto)

    /** Troca a modalidade, se a forma atual a aceitar. */
    fun comModalidade(nova: Modalidade): FormularioLancamento = if (nova in modalidadesPermitidas()) copy(modalidade = nova) else this

    companion object {
        /** Saída de hoje na primeira conta ativa, com a última forma usada (ou Pix, na primeira vez). */
        fun novo(
            data: LocalDate,
            contas: List<Conta>,
            ultimaForma: FormaTransacao?,
        ): FormularioLancamento =
            FormularioLancamento(
                tipo = TipoLancamento.SAIDA,
                data = data,
                contaId = contas.firstOrNull { !it.arquivada }?.id,
            ).comForma(ultimaForma ?: FormaTransacao.PIX)
    }
}
