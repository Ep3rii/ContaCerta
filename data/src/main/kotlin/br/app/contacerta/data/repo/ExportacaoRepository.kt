package br.app.contacerta.data.repo

import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.filter.FiltroLancamentos
import br.app.contacerta.domain.filter.Ordenacao
import kotlinx.datetime.LocalDateTime
import java.io.OutputStream

/** Exportação da lista filtrada (FR-024, US4-7). */
interface ExportacaoRepository {
    /**
     * Grava em [saida] os lançamentos da lista atual ([filtro], [periodo] e [ordenacao]), no [formato] pedido.
     * Uma transferência criada no app sai em duas linhas (FR-001a). Retorna a quantidade de linhas gravadas.
     */
    suspend fun exportar(
        formato: FormatoExportacao,
        filtro: FiltroLancamentos,
        periodo: Periodo,
        ordenacao: Ordenacao,
        saida: OutputStream,
    ): Int

    companion object {
        /** Nome sugerido: `contacerta-lancamentos-AAAAMMDD-HHMM.csv` (contracts/file-formats.md). */
        fun nomeSugerido(
            formato: FormatoExportacao,
            agora: LocalDateTime,
        ): String =
            "contacerta-lancamentos-%04d%02d%02d-%02d%02d.%s".format(
                agora.year,
                agora.month.ordinal + 1,
                agora.day,
                agora.hour,
                agora.minute,
                formato.extensao,
            )
    }
}
