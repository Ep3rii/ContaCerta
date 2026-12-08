package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.Id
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
)
