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
) {
    /** Troca a forma; a modalidade continua se a nova forma a aceitar e, senão, volta para "na hora". */
    fun comForma(nova: FormaTransacao): FormularioLancamento =
        copy(forma = nova, modalidade = modalidade?.takeIf { it in nova.modalidades } ?: Modalidade.NA_HORA)

    /** Troca a modalidade, se a forma atual a aceitar. */
    fun comModalidade(nova: Modalidade): FormularioLancamento =
        if (forma?.modalidades?.contains(nova) ==
            true
        ) {
            copy(modalidade = nova)
        } else {
            this
        }
}
