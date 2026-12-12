package br.app.contacerta.ui.lancamentos

import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Money
import kotlinx.datetime.LocalDate

/** Linha da lista. Uma transferência criada no app aparece como um único item (FR-001a). */
data class ItemLancamento(
    val id: Id,
    val data: LocalDate,
    val descricao: String,
    val detalhe: String,
    val valor: Money,
    val tipo: TipoItem,
    val futuro: Boolean,
    val transferenciaDePara: Pair<String, String>? = null,
    /** "2/10" numa parcela. */
    val parcela: String? = null,
    /** Mês de uma repetição criada de uma vez (spec 021): excluir pergunta o alcance. */
    val emSerie: Boolean = false,
)
