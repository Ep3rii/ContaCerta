package br.app.contacerta.data.repo

import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.paraDominio
import br.app.contacerta.data.files.CsvWriter
import br.app.contacerta.data.files.XlsxWriter
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.exportacao.LinhaExportacao
import br.app.contacerta.domain.filter.FiltroLancamentos
import br.app.contacerta.domain.filter.Ordenacao
import br.app.contacerta.domain.model.Lancamento
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDateTime
import java.io.OutputStream

/** Formatos de exportação (FR-024). */
enum class FormatoExportacao(
    val extensao: String,
    val tipoMime: String,
) {
    CSV("csv", "text/csv"),
    XLSX("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
}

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

/** Implementação sobre a consulta da US3 e o Room. */
class ExportacaoRepositoryImpl(
    private val db: ContaCertaDatabase,
    private val consulta: ConsultaLancamentosRepository,
) : ExportacaoRepository {
    override suspend fun exportar(
        formato: FormatoExportacao,
        filtro: FiltroLancamentos,
        periodo: Periodo,
        ordenacao: Ordenacao,
        saida: OutputStream,
    ): Int =
        withContext(Dispatchers.IO) {
            val linhas = linhas(consulta.listar(filtro, periodo, ordenacao))
            when (formato) {
                FormatoExportacao.CSV -> CsvWriter.escrever(saida, linhas.asSequence())
                FormatoExportacao.XLSX -> XlsxWriter.escrever(saida, linhas.asSequence())
            }
            linhas.size
        }

    /** Converte a lista visível em linhas de arquivo, pondo o outro lado de cada transferência logo depois. */
    private suspend fun linhas(visiveis: List<Lancamento>): List<LinhaExportacao> {
        val dao = db.exportacaoDao()
        val ids = visiveis.mapNotNull { it.transferenciaId }.distinct()
        val lados =
            ids.chunked(LIMITE_PARAMETROS).flatMap {
                dao.ladosDasTransferencias(it)
            }.map { it.paraDominio() }.groupBy { it.transferenciaId }
        val ordenados = LinkedHashMap<String, Lancamento>()
        for (l in visiveis) {
            ordenados.putIfAbsent(l.id, l)
            l.transferenciaId?.let { tid ->
                lados[tid].orEmpty().sortedByDescending { it.id == l.id }.forEach { ordenados.putIfAbsent(it.id, it) }
            }
        }
        val contas = dao.nomesContas().associate { it.id to it.nome }
        val categorias = dao.nomesCategorias().associate { it.id to it.nome }
        val subcategorias = dao.nomesSubcategorias().associate { it.id to it.nome }
        val grupos = dao.nomesGrupos().associate { it.id to it.nome }
        return ordenados.values.map { l ->
            LinhaExportacao(
                data = l.data,
                conta = contas[l.contaId].orEmpty(),
                descricao = l.descricao,
                categoria = categorias[l.categoriaId].orEmpty(),
                subcategoria = l.subcategoriaId?.let { subcategorias[it] }.orEmpty(),
                entrada = l.entrada,
                saida = l.saida,
                transfEntrada = l.transfEntrada,
                transfSaida = l.transfSaida,
                contaVinculada = l.contaVinculadaId?.let { contas[it] }.orEmpty(),
                grupo = grupos[l.grupoId].orEmpty(),
            )
        }
    }

    private companion object {
        /** O SQLite aceita até 999 parâmetros por consulta nas versões antigas do Android. */
        const val LIMITE_PARAMETROS = 900
    }
}
