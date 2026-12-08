package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.OrigemLancamento
import br.app.contacerta.domain.repo.FalhaDeGravacaoException
import br.app.contacerta.domain.repo.LancamentoRepository
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.number
import kotlinx.datetime.plusMonth
import java.util.UUID

/**
 * Repetição mensal (spec 003, FR-011). Só o lançamento mais recente da série tem `repetirDia`; quando chega a data
 * do mês seguinte, ele é copiado e a marca passa para a cópia. Excluir ou desmarcar o mais recente encerra a série.
 */
class GerarRepeticoes(
    private val repo: LancamentoRepository,
) {
    /**
     * Cria as cópias que já venceram até [hoje], inclusive as de meses em que o app não foi aberto. Uma falha de
     * gravação é devolvida, para registro: a próxima chamada continua de onde parou.
     */
    suspend operator fun invoke(hoje: LocalDate): FalhaDeGravacaoException? =
        try {
            gerar(hoje)
            null
        } catch (e: FalhaDeGravacaoException) {
            e
        }

    private suspend fun gerar(hoje: LocalDate) {
        repo.obterRepetindo().groupBy { it.transferenciaId ?: it.id }.values.forEach { lados ->
            // Transferência sem um dos lados marcado (arquivo alterado por fora): não copia pela metade.
            if (lados.size == 2 || lados.single().transferenciaId == null) avancar(lados, hoje)
        }
    }

    private suspend fun avancar(
        inicio: List<Lancamento>,
        hoje: LocalDate,
    ) {
        var atual = inicio
        while (proximaData(atual.first()) <= hoje) {
            val copias = copiar(atual)
            if (!repo.avancarRepeticao(atual.map { it.id }, copias)) return
            atual = copias
        }
    }

    private fun copiar(lados: List<Lancamento>): List<Lancamento> {
        val data = proximaData(lados.first())
        return lados.map {
            it.copy(
                id = derivar(it.id, data),
                data = data,
                transferenciaId = it.transferenciaId?.let { t -> derivar(t, data) },
                repetirDia = lados.first().repetirDia,
                origem = OrigemLancamento.MANUAL,
                importacaoId = null,
            )
        }
    }

    /** O mesmo id em todos os aparelhos: ao sincronizar, a cópia feita em cada um é a mesma. */
    private fun derivar(
        id: Id,
        data: LocalDate,
    ): Id = UUID.nameUUIDFromBytes("$id:${data.year}-${data.month.number}".toByteArray()).toString()

    companion object {
        /** Data do mês seguinte, no dia da repetição ou no último dia de um mês mais curto. */
        fun proximaData(l: Lancamento): LocalDate {
            val mes = YearMonth(l.data.year, l.data.month).plusMonth()
            return LocalDate(mes.year, mes.month, (l.repetirDia ?: l.data.day).coerceIn(1, mes.numberOfDays))
        }
    }
}
