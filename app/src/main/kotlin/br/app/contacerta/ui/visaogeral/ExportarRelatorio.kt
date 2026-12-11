package br.app.contacerta.ui.visaogeral

import android.content.Context
import br.app.contacerta.R
import br.app.contacerta.data.files.FormatoRelatorio
import br.app.contacerta.data.files.PdfRelatorioWriter
import br.app.contacerta.data.files.XlsxRelatorioWriter
import br.app.contacerta.di.Agora
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.relatorio.DocumentoRelatorio
import br.app.contacerta.domain.relatorio.EntradaDocumento
import br.app.contacerta.domain.relatorio.MontarDocumento
import br.app.contacerta.domain.repo.CadastroRepository
import br.app.contacerta.domain.repo.ConfigRepository
import br.app.contacerta.domain.repo.RelatorioRepository
import br.app.contacerta.domain.repo.ResumoRepository
import br.app.contacerta.ui.cadastros.rotulo
import br.app.contacerta.ui.lancamentos.rotulo
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.io.OutputStream
import javax.inject.Inject

/** Gera o relatório completo do período em PDF ou planilha, com os mesmos números da tela (spec 014, US4). */
class ExportarRelatorio
    @Inject
    constructor(
        @param:ApplicationContext private val contexto: Context,
        private val fontes: FontesRelatorio,
        private val relatorios: RelatorioRepository,
        private val resumos: ResumoRepository,
        private val cadastros: CadastroRepository,
        private val config: ConfigRepository,
        private val agora: Agora,
    ) {
        /** Grava o relatório do [periodo] em [saida]. Não fecha o stream. */
        suspend fun gravar(
            formato: FormatoRelatorio,
            periodo: Periodo,
            saida: OutputStream,
        ) {
            val documento = documento(periodo)
            when (formato) {
                FormatoRelatorio.PDF -> PdfRelatorioWriter.escrever(saida, documento)
                FormatoRelatorio.XLSX -> XlsxRelatorioWriter.escrever(saida, documento)
            }
        }

        /** Nome sugerido: `contacerta-relatorio-AAAAMMDD-HHMM.pdf`. */
        fun nomeSugerido(formato: FormatoRelatorio): String {
            val a = agora.dataHora()
            return "contacerta-relatorio-%04d%02d%02d-%02d%02d.%s".format(
                a.year,
                a.month.ordinal + 1,
                a.day,
                a.hour,
                a.minute,
                formato.extensao,
            )
        }

        private suspend fun documento(periodo: Periodo): DocumentoRelatorio {
            val metas = config.observar().first()
            val faixas = listOf(FaixaRegra.NECESSIDADES, FaixaRegra.DESEJOS, FaixaRegra.FUTURO)
            val formas = resumos.observarDespesasPorForma(periodo).first().toList().sortedByDescending { it.second.cents }
            return MontarDocumento.montar(
                EntradaDocumento(
                    rotuloPeriodo = periodo.rotulo(),
                    geradoEm = agora.dataHora(),
                    relatorio = fontes.observar(periodo).first(),
                    regra = fontes.observarRegra(periodo).first(),
                    nomesFaixas = faixas.associateWith { metas.nome(it) ?: contexto.getString(it.rotulo()) },
                    despesasPorCategoria = resumos.observarDespesasPorCategoria(periodo).first(),
                    despesasPorForma = formas.map { (f, v) -> contexto.getString(f?.rotulo() ?: R.string.forma_nao_informada) to v },
                    lancamentos = relatorios.observarDoPeriodo(periodo).first(),
                    nomesContas = cadastros.observarContas().first().associate { it.id to it.nome },
                    nomesCategorias = cadastros.observarCategorias().first().associate { it.id to it.nome },
                ),
            )
        }
    }
