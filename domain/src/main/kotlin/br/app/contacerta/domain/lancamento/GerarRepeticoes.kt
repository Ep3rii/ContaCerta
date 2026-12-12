package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.OrigemLancamento
import br.app.contacerta.domain.repo.FalhaDeGravacaoException
import br.app.contacerta.domain.repo.LancamentoRepository
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.plusMonth
import java.util.UUID

/**
 * Repetição mensal (spec 003, FR-011). Só o lançamento mais recente da série tem `repetirDia`; ele é copiado mês a mês e
 * a marca passa para a cópia. Desde a spec 021, a série é criada de uma vez: com prazo ([Lancamento.repetirAte]), até o
 * último mês; sem fim, até [MESES_A_FRENTE] meses depois de hoje, e anda a cada abertura do app. Todas as cópias levam o
 * mesmo [Lancamento.serieId]. Excluir ou desmarcar o mais recente encerra a série.
 */
class GerarRepeticoes(
    private val repo: LancamentoRepository,
) {
    /**
     * Cria as cópias até o fim do prazo ou até [MESES_A_FRENTE] meses depois de [hoje]. Uma falha de gravação é
     * devolvida, para registro: a próxima chamada continua de onde parou.
     */
    suspend operator fun invoke(hoje: LocalDate): FalhaDeGravacaoException? =
        try {
            gerar(hoje)
            null
        } catch (e: FalhaDeGravacaoException) {
            e
        }

    /**
     * Cria só a próxima cópia de [lados] (o mais recente da série), passando a marca para ela. Usado ao excluir só o último
     * mês de uma série sem fim, para a repetição não parar (spec 021). Retorna `false` se não foi possível.
     */
    suspend fun estenderUmMes(lados: List<Lancamento>): Boolean {
        val primeiro = lados.first()
        val data = proximaData(primeiro)
        return dentroDoPrazo(primeiro, data) && repo.avancarRepeticao(lados.map { it.id }, copiar(lados))
    }

    private suspend fun gerar(hoje: LocalDate) {
        val limite = YearMonth(hoje.year, hoje.month).plus(MESES_A_FRENTE, DateTimeUnit.MONTH).lastDay
        repo.obterRepetindo().groupBy { it.transferenciaId ?: it.id }.values.forEach { lados ->
            // Transferência sem um dos lados marcado (arquivo alterado por fora): não copia pela metade.
            if (lados.size == 2 || lados.single().transferenciaId == null) avancar(lados, limite)
        }
    }

    private suspend fun avancar(
        inicio: List<Lancamento>,
        limite: LocalDate,
    ) {
        var atual = inicio
        // Com prazo, a série inteira; sem fim, até o [limite].
        val fim = inicio.first().repetirAte ?: limite
        while (proximaData(atual.first()).let { it <= fim && dentroDoPrazo(atual.first(), it) }) {
            val copias = copiar(atual)
            if (!repo.avancarRepeticao(atual.map { it.id }, copias)) return
            atual = copias
        }
    }

    private fun copiar(lados: List<Lancamento>): List<Lancamento> {
        val primeiro = lados.first()
        val data = proximaData(primeiro)
        // A última cópia do prazo sai sem a marca: a série termina sem deixar nada repetindo.
        val continua = dentroDoPrazo(primeiro, proximaData(primeiro.copy(data = data)))
        // Série antiga, de antes da spec 021: o id dela vem do lançamento que repetia.
        val serie = primeiro.serieId ?: primeiro.transferenciaId ?: primeiro.id
        return lados.map {
            it.copy(
                id = derivar(it.id, data),
                data = data,
                transferenciaId = it.transferenciaId?.let { t -> derivar(t, data) },
                repetirDia = primeiro.repetirDia.takeIf { continua },
                repetirAte = primeiro.repetirAte.takeIf { continua },
                origem = OrigemLancamento.MANUAL,
                importacaoId = null,
                serieId = serie,
            )
        }
    }

    /** O mesmo id em todos os aparelhos: ao sincronizar, a cópia feita em cada um é a mesma. */
    private fun derivar(
        id: Id,
        data: LocalDate,
    ): Id = UUID.nameUUIDFromBytes("$id:${data.year}-${data.month.number}".toByteArray()).toString()

    private fun dentroDoPrazo(
        l: Lancamento,
        data: LocalDate,
    ): Boolean = l.repetirAte?.let { data <= it } ?: true

    companion object {
        /** Quantos meses depois de hoje uma série sem fim já fica criada (spec 021). */
        const val MESES_A_FRENTE = 12

        /** Data do mês seguinte, no dia da repetição ou no último dia de um mês mais curto. */
        fun proximaData(l: Lancamento): LocalDate {
            val mes = YearMonth(l.data.year, l.data.month).plusMonth()
            return LocalDate(mes.year, mes.month, (l.repetirDia ?: l.data.day).coerceIn(1, mes.numberOfDays))
        }
    }
}
