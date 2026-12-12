package br.app.contacerta.domain.model

import br.app.contacerta.domain.filter.TextoNormalizado
import kotlinx.datetime.LocalDate

/**
 * Movimentação financeira (data-model.md › Lançamento). Valores em centavos, sempre ≥ 0.
 * Uma transferência criada no app são dois lançamentos com o mesmo [transferenciaId] (FR-001a).
 * [repetirDia] (1 a 31) existe só no lançamento mais recente de uma repetição mensal (spec 003); todos os lançamentos
 * da mesma repetição têm o mesmo [serieId] (spec 021).
 * Forma, modalidade e parcela vêm da spec 006.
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
    /** Último dia em que a repetição ainda cria uma cópia (spec 014); `null` repete sem fim. */
    val repetirAte: LocalDate? = null,
    /** Forma de transação; `null` nos lançamentos antigos ("Não informada"). */
    val forma: FormaTransacao? = null,
    val modalidade: Modalidade? = null,
    /** Parcelas da mesma compra têm o mesmo [parcelamentoId]; [parcela] vai de 1 a [parcelas]. */
    val parcelamentoId: Id? = null,
    val parcela: Int? = null,
    val parcelas: Int? = null,
    /** Liga os lançamentos de uma repetição mensal, criados de uma vez (spec 021); `null` fora de uma série. */
    val serieId: Id? = null,
) {
    val descricaoNorm: String get() = TextoNormalizado.normalizar(descricao)

    companion object {
        const val DESCRICAO_MAX = 140
        const val OBSERVACAO_MAX = 500
    }
}
