package br.app.contacerta.data.db

import androidx.paging.PagingSource
import androidx.test.core.app.ApplicationProvider
import br.app.contacerta.data.db.dao.ConsultaSql
import br.app.contacerta.data.repo.CadastroRepositoryImpl
import br.app.contacerta.data.repo.ConsultaLancamentosRepositoryImpl
import br.app.contacerta.data.repo.LancamentoRepositoryImpl
import br.app.contacerta.data.testutil.MetadadosFake
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.filter.CampoOrdenacao
import br.app.contacerta.domain.filter.FiltroFaixa
import br.app.contacerta.domain.filter.FiltroLancamentos
import br.app.contacerta.domain.filter.Ordenacao
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.domain.model.TipoLancamento
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** T075 — a consulta SQL da lista filtrada coincide com a regra F1 do domínio, inclusive ordenação e totais. */
@RunWith(RobolectricTestRunner::class)
class LancamentoFiltroDaoTest {
    private lateinit var db: ContaCertaDatabase
    private lateinit var lancamentos: LancamentoRepositoryImpl
    private lateinit var consulta: ConsultaLancamentosRepositoryImpl
    private val descricoes = listOf("Supermercado Pão", "PIX Maria", "pix joão", "Café 100%", "conta_luz", "Aluguel", "Uber")

    @Before
    fun setUp() =
        runTest {
            db = DatabaseFactory.emMemoria(ApplicationProvider.getApplicationContext())
            val meta = MetadadosFake()
            lancamentos = LancamentoRepositoryImpl(db, meta)
            consulta = ConsultaLancamentosRepositoryImpl(db)
            val cadastros = CadastroRepositoryImpl(db, meta)
            listOf("a", "b", "c").forEach { cadastros.salvarConta(Conta(it, "Conta $it", TipoConta.CORRENTE, cor = 0, icone = "banco")) }
            cadastros.salvarCategoria(Categoria("ali", "Alimentação", TipoCategoria.DESPESA))
            cadastros.salvarCategoria(Categoria("rec", "Receitas", TipoCategoria.RECEITA))
            cadastros.salvarCategoria(Categoria("ts", "TRANSF SAIDA", TipoCategoria.TRANSFERENCIA))
            cadastros.salvarCategoria(Categoria("te", "TRANSF ENTRADA", TipoCategoria.TRANSFERENCIA))
        }

    @After
    fun tearDown() = db.close()

    @Test
    fun `recentes trazem as ultimas ate a data, na ordem da lista`() =
        runTest {
            popular()
            val ate = LocalDate(2026, 6, 15)
            val esperado = consulta.listar(FiltroLancamentos(dataFinal = ate), Periodo.TODOS, Ordenacao.PADRAO).take(3)
            assertEquals(3, esperado.size)
            assertEquals(esperado, consulta.observarRecentes(ate, 3).first())
        }

    private suspend fun popular() {
        val r = Random(5)
        repeat(250) { i ->
            val data = LocalDate(2025 + r.nextInt(2), 1 + r.nextInt(12), 1 + r.nextInt(28))
            val conta = listOf("a", "b", "c")[r.nextInt(3)]
            val receita = r.nextInt(4) == 0
            lancamentos.salvar(
                Lancamento(
                    id = "l$i",
                    data = data,
                    tipo = TipoLancamento.SAIDA,
                    contaId = conta,
                    descricao = descricoes[r.nextInt(descricoes.size)],
                    categoriaId = if (receita) "rec" else "ali",
                    grupoId = if (r.nextBoolean()) "g1" else "g2",
                    entrada = Money(if (receita) r.nextLong(1, 900_000) else 0),
                    saida = Money(if (receita) 0 else r.nextLong(1, 900_000)),
                ),
            )
        }
        repeat(20) { i ->
            val data = LocalDate(2026, 1 + i % 12, 10)

            fun lado(
                id: String,
                conta: String,
                vinculada: String,
                saida: Boolean,
            ) = Lancamento(
                id = id,
                data = data,
                tipo = TipoLancamento.TRANSFERENCIA,
                contaId = conta,
                contaVinculadaId = vinculada,
                descricao = "Reserva $i",
                categoriaId = if (saida) "ts" else "te",
                grupoId = "g1",
                transfSaida = Money(if (saida) 10_000L + i else 0),
                transfEntrada = Money(if (saida) 0 else 10_000L + i),
                transferenciaId = "t$i",
            )
            lancamentos.salvarTransferencia(lado("ts$i", "a", "b", true), lado("te$i", "b", "a", false))
        }
        lancamentos.excluir("l3")
    }

    @Test
    fun `SQL coincide com o dominio em filtros, periodos e ordenacoes`() =
        runTest {
            popular()
            val todos = lancamentos.observarTodos().first()
            val filtros =
                listOf(
                    FiltroLancamentos.VAZIO,
                    FiltroLancamentos(texto = "pix"),
                    FiltroLancamentos(texto = "JOAO"),
                    FiltroLancamentos(texto = "100%"),
                    FiltroLancamentos(texto = "_"),
                    FiltroLancamentos(contaId = "b"),
                    FiltroLancamentos(contaId = "b", texto = "reserva"),
                    FiltroLancamentos(categoriaId = "rec", regra = FiltroFaixa(FaixaRegra.DESEJOS, listOf("g2"))),
                    FiltroLancamentos(regra = FiltroFaixa(FaixaRegra.NECESSIDADES, listOf("g1", "g2"))),
                    FiltroLancamentos(regra = FiltroFaixa(FaixaRegra.FUTURO, emptyList())),
                    FiltroLancamentos(mes = 3),
                    FiltroLancamentos(dataInicial = LocalDate(2025, 6, 1), dataFinal = LocalDate(2025, 9, 30)),
                )
            val periodos = listOf(Periodo.TODOS, Periodo(0, 2025), Periodo(3, 2026))
            val ordens =
                listOf(
                    Ordenacao.PADRAO,
                    Ordenacao(CampoOrdenacao.DATA, true),
                    Ordenacao(CampoOrdenacao.ENTRADA, false),
                    Ordenacao(CampoOrdenacao.SAIDA, true),
                )
            for (f in filtros) {
                for (p in periodos) {
                    val esperado = FiltroLancamentos.aplicar(todos, f, p, Ordenacao.PADRAO)
                    assertEquals(FiltroLancamentos.totais(esperado), consulta.observarTotais(f, p).first(), "totais $f ${p.rotulo()}")
                    for (o in ordens) {
                        val sql = consulta.listar(f, p, o)
                        val dominio = FiltroLancamentos.aplicar(todos, f, p, o)
                        assertEquals(dominio.map { it.id }.toSet(), sql.map { it.id }.toSet(), "conjunto $f ${p.rotulo()} $o")
                        // Ordem: o campo ordenado sai na mesma sequência (empates podem variar só entre valores iguais).
                        val chave: (Lancamento) -> Comparable<*> =
                            when (o.campo) {
                                CampoOrdenacao.DATA -> { l -> l.data }
                                CampoOrdenacao.ENTRADA -> { l -> l.entrada.cents }
                                CampoOrdenacao.SAIDA -> { l -> l.saida.cents }
                            }
                        assertEquals(dominio.map(chave), sql.map(chave), "ordem $f ${p.rotulo()} $o")
                    }
                }
            }
        }

    @Test
    fun `paginacao entrega a primeira pagina na ordem padrao`() =
        runTest {
            popular()
            val fonte = db.lancamentoFiltroDao().paginar(ConsultaSql.lista(FiltroLancamentos.VAZIO, Periodo.TODOS, Ordenacao.PADRAO))
            val pagina = fonte.load(PagingSource.LoadParams.Refresh(key = null, loadSize = 30, placeholdersEnabled = false))
            assertIs<PagingSource.LoadResult.Page<Int, *>>(pagina)
            assertEquals(30, pagina.data.size)
            val esperado =
                FiltroLancamentos.aplicar(
                    lancamentos.observarTodos().first(),
                    FiltroLancamentos.VAZIO,
                    Periodo.TODOS,
                    Ordenacao.PADRAO,
                )
            assertEquals(
                esperado.take(30).map {
                    it.data
                },
                pagina.data.map { LocalDate.fromEpochDays((it as br.app.contacerta.data.db.entity.LancamentoEntity).data) },
            )
        }
}
