package br.app.contacerta.data.repo

import androidx.test.core.app.ApplicationProvider
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.DatabaseFactory
import br.app.contacerta.data.testutil.MetadadosFake
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.filter.FiltroLancamentos
import br.app.contacerta.domain.filter.Ordenacao
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.Subcategoria
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.domain.model.TipoLancamento
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream
import kotlin.test.assertEquals

/** T102 — exportação da lista filtrada: nomes atuais, transferência em duas linhas e nome sugerido. */
@RunWith(RobolectricTestRunner::class)
class ExportacaoRepositoryTest {
    private lateinit var db: ContaCertaDatabase
    private lateinit var repo: ExportacaoRepositoryImpl

    @Before
    fun setUp() =
        runTest {
            db = DatabaseFactory.emMemoria(ApplicationProvider.getApplicationContext())
            val meta = MetadadosFake()
            val cadastros = CadastroRepositoryImpl(db, meta)
            cadastros.salvarConta(Conta("inter", "Inter", TipoConta.CORRENTE, cor = 0, icone = "banco"))
            cadastros.salvarConta(Conta("nubank", "Nubank", TipoConta.CORRENTE, cor = 0, icone = "banco"))
            cadastros.salvarGrupo(Grupo("nec", "Necessidades", FaixaRegra.NECESSIDADES))
            cadastros.salvarGrupo(Grupo("tr", "Transferência", FaixaRegra.NENHUMA))
            cadastros.salvarCategoria(Categoria("ali", "Alimentação", TipoCategoria.DESPESA))
            cadastros.salvarCategoria(Categoria("ts", "TRANSF SAIDA", TipoCategoria.TRANSFERENCIA))
            cadastros.salvarCategoria(Categoria("te", "TRANSF ENTRADA", TipoCategoria.TRANSFERENCIA))
            cadastros.salvarSubcategoria(Subcategoria("mer", "ali", "Mercado"))
            val lancamentos = LancamentoRepositoryImpl(db, meta)
            lancamentos.salvar(
                Lancamento(
                    "m",
                    LocalDate(2026, 3, 12),
                    TipoLancamento.SAIDA,
                    "nubank",
                    null,
                    "Supermercado",
                    "ali",
                    "mer",
                    "nec",
                    saida = Money(48_730),
                ),
            )
            val base =
                Lancamento(
                    "s",
                    LocalDate(2026, 3, 11),
                    TipoLancamento.TRANSFERENCIA,
                    "inter",
                    "nubank",
                    "Reserva",
                    "ts",
                    null,
                    "tr",
                    transferenciaId = "t",
                )
            lancamentos.salvarTransferencia(
                base.copy(transfSaida = Money(50_000)),
                base.copy(id = "e", contaId = "nubank", contaVinculadaId = "inter", categoriaId = "te", transfEntrada = Money(50_000)),
            )
            repo = ExportacaoRepositoryImpl(db, ConsultaLancamentosRepositoryImpl(db))
        }

    @After
    fun tearDown() = db.close()

    private suspend fun csv(filtro: FiltroLancamentos = FiltroLancamentos.VAZIO): List<String> {
        val saida = ByteArrayOutputStream()
        val quantidade = repo.exportar(FormatoExportacao.CSV, filtro, Periodo.TODOS, Ordenacao.PADRAO, saida)
        return saida.toString(Charsets.UTF_8).removePrefix("\uFEFF").trimEnd().split("\r\n").drop(1).also {
            assertEquals(quantidade, it.size)
        }
    }

    @Test
    fun `transferencia sai em duas linhas com os nomes atuais`() =
        runTest {
            assertEquals(
                listOf(
                    "12/03/2026;Nubank;Supermercado;Alimentação;Mercado;;487,30;;;;Necessidades;;",
                    "11/03/2026;Inter;Reserva;TRANSF SAIDA;;;;;500,00;Nubank;Transferência;;",
                    "11/03/2026;Nubank;Reserva;TRANSF ENTRADA;;;;500,00;;Inter;Transferência;;",
                ),
                csv(),
            )
        }

    @Test
    fun `segue o filtro atual e poe primeiro o lado da conta filtrada`() =
        runTest {
            val linhas = csv(FiltroLancamentos(contaId = "nubank"))
            assertEquals(3, linhas.size)
            assertEquals("11/03/2026;Nubank;Reserva;TRANSF ENTRADA;;;;500,00;;Inter;Transferência;;", linhas[1])
            assertEquals(
                listOf("12/03/2026;Nubank;Supermercado;Alimentação;Mercado;;487,30;;;;Necessidades;;"),
                csv(FiltroLancamentos(texto = "super")),
            )
        }

    @Test
    fun `xlsx e nome sugerido`() =
        runTest {
            val saida = ByteArrayOutputStream()
            assertEquals(3, repo.exportar(FormatoExportacao.XLSX, FiltroLancamentos.VAZIO, Periodo.TODOS, Ordenacao.PADRAO, saida))
            assertEquals(0x50, saida.toByteArray()[0].toInt())
            assertEquals(
                "contacerta-lancamentos-20260305-0907.xlsx",
                ExportacaoRepository.nomeSugerido(FormatoExportacao.XLSX, LocalDateTime(2026, 3, 5, 9, 7)),
            )
        }
}
