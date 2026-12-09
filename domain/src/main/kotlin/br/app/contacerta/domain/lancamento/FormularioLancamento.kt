package br.app.contacerta.domain.lancamento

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
    /** Forma de transação e como foi usada (spec 006); `null` num lançamento antigo, até a pessoa escolher. */
    val forma: FormaTransacao? = null,
    val modalidade: Modalidade? = null,
    /** Quantas parcelas, numa compra parcelada nova. */
    val parcelasTexto: String = "",
    /** Ao editar uma parcela: qual é ela e de quantas. */
    val parcela: Int? = null,
    val parcelas: Int? = null,
) {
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

    /** Troca a modalidade, se a forma atual a aceitar. */
    fun comModalidade(nova: Modalidade): FormularioLancamento = if (nova in modalidadesPermitidas()) copy(modalidade = nova) else this
}
