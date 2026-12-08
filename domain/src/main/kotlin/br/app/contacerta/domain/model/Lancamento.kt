package br.app.contacerta.domain.model

import br.app.contacerta.domain.filter.TextoNormalizado
import kotlinx.datetime.LocalDate

/** Tipo derivado do lançamento (regra L1 do data-model). `MISTO` só ocorre por importação. */
enum class TipoLancamento { ENTRADA, SAIDA, TRANSFERENCIA, MISTO }

/** Origem do lançamento (data-model.md `Lançamento.origem`). Não existe origem "exemplo" (FR-026). */
enum class OrigemLancamento { MANUAL, IMPORTACAO }

/**
 * Movimentação financeira (data-model.md › Lançamento). Valores em centavos, sempre ≥ 0.
 * Uma transferência criada no app são dois lançamentos com o mesmo [transferenciaId] (FR-001a).
 * [repetirDia] (1 a 31) existe só no lançamento mais recente de uma repetição mensal (spec 003).
 */
data class Lancamento(
    val id: Id,
    val data: LocalDate,
    val tipo: TipoLancamento,
    val contaId: Id,
    val contaVinculadaId: Id? = null,
    val descricao: String,
    val categoriaId: Id,
    val subcategoriaId: Id? = null,
    val grupoId: Id,
    val entrada: Money = Money.ZERO,
    val saida: Money = Money.ZERO,
    val transfEntrada: Money = Money.ZERO,
    val transfSaida: Money = Money.ZERO,
    val observacao: String? = null,
    val origem: OrigemLancamento = OrigemLancamento.MANUAL,
    val importacaoId: Id? = null,
    val transferenciaId: Id? = null,
    val ehTransferencia: Boolean = false,
    val repetirDia: Int? = null,
) {
    val descricaoNorm: String get() = TextoNormalizado.normalizar(descricao)

    companion object {
        const val DESCRICAO_MAX = 140
        const val OBSERVACAO_MAX = 500
    }
}
