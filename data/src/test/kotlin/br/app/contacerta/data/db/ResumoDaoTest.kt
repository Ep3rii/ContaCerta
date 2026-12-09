package br.app.contacerta.data.db

import androidx.test.core.app.ApplicationProvider
import br.app.contacerta.data.repo.CadastroRepositoryImpl
import br.app.contacerta.data.repo.LancamentoRepositoryImpl
import br.app.contacerta.data.repo.ResumoContasRepositoryImpl
import br.app.contacerta.data.repo.ResumoRepositoryImpl
import br.app.contacerta.data.testutil.MetadadosFake
import br.app.contacerta.domain.calc.DespesasPorForma
import br.app.contacerta.domain.calc.DetalheCategoria
import br.app.contacerta.domain.calc.DinheiroGuardado
import br.app.contacerta.domain.calc.GraficoDoPeriodo
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.RankingCategorias
import br.app.contacerta.domain.calc.Regra503020
import br.app.contacerta.domain.calc.ResumoPeriodo
import br.app.contacerta.domain.calc.ResumoPorConta
import br.app.contacerta.domain.calc.SaldoConta
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.FormaTransacao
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
import kotlin.test.assertNull

/** T060 — as agregações SQL coincidem com o cálculo em memória do domínio (research R11). */
@RunWith(RobolectricTestRunner::class)
class ResumoDaoTest {
    private lateinit var db: ContaCertaDatabase
    private lateinit var lancamentos: LancamentoRepositoryImpl
    private lateinit var resumos: ResumoRepositoryImpl
    private val contas =
        listOf(
            Conta("a", "Conta a", TipoConta.CORRENTE, cor = 0, icone = "banco"),
            Conta("b", "Conta b", TipoConta.POUPANCA, cor = 0, icone = "banco"),
        )
    private val categorias =
        listOf(
            Categoria("ali", "Alimentação", TipoCategoria.DESPESA),
            Categoria("mor", "Moradia", TipoCategoria.DESPESA),
            Categoria("laz", "Lazer", TipoCategoria.DESPESA),
            Categoria("rec", "Receitas", TipoCategoria.RECEITA),
            Categoria("amb", "Não Classificado", TipoCategoria.AMBOS),
            Categoria("te", "TRANSF ENTRADA", TipoCategoria.TRANSFERENCIA),
            Categoria("ts", "TRANSF SAIDA", TipoCategoria.TRANSFERENCIA),
        )

    @Before
    fun setUp() =
        runTest {
            db = DatabaseFactory.emMemoria(ApplicationProvider.getApplicationContext())
            val meta = MetadadosFake()
            lancamentos = LancamentoRepositoryImpl(db, meta)
            resumos = ResumoRepositoryImpl(db)
            val cadastros = CadastroRepositoryImpl(db, meta)
            contas.forEach { cadastros.salvarConta(it) }
            categorias.forEach { cadastros.salvarCategoria(it) }
        }

    @After
    fun tearDown() = db.close()

    private fun massa(): List<Lancamento> {
        val r = Random(20261204)
        val datas =
            listOf(
                LocalDate(2025, 12, 31),
                LocalDate(2026, 1, 1),
                LocalDate(2026, 3, 10),
                LocalDate(2026, 3, 31),
                LocalDate(2028, 2, 29),
            )
        return (0 until 300).map { i ->
            val cat = categorias[r.nextInt(categorias.size)]
            val aleatoria = LocalDate(2025 + r.nextInt(3), 1 + r.nextInt(12), 1 + r.nextInt(28))
            val data = if (i % 5 == 0) datas[r.nextInt(datas.size)] else aleatoria
            val v = { Money(r.nextLong(1, 500_000)) }
            val valores =
                when {
                    cat.tipo == TipoCategoria.TRANSFERENCIA && r.nextBoolean() -> listOf(v(), Money.ZERO, Money.ZERO, Money.ZERO) // D1
                    cat.id == "te" -> listOf(Money.ZERO, Money.ZERO, v(), Money.ZERO)
                    cat.id == "ts" -> listOf(Money.ZERO, Money.ZERO, Money.ZERO, v())
                    cat.tipo == TipoCategoria.RECEITA -> listOf(v(), Money.ZERO, Money.ZERO, Money.ZERO)
                    cat.tipo == TipoCategoria.AMBOS -> listOf(v(), v(), Money.ZERO, Money.ZERO) // misto
                    else -> listOf(Money.ZERO, v(), Money.ZERO, Money.ZERO)
                }
            Lancamento(
                id = "l$i",
                data = data,
                tipo = TipoLancamento.SAIDA,
                contaId = if (i % 2 == 0) "a" else "b",
                descricao = "Lançamento $i",
                categoriaId = cat.id,
                grupoId = "g",
                entrada = valores[0],
                saida = valores[1],
                transfEntrada = valores[2],
                transfSaida = valores[3],
                forma = FormaTransacao.entries.getOrNull(i % 5),
            )
        }
    }

    @Test
    fun `resumo, grafico e categorias em SQL coincidem com o dominio em varios periodos`() =
        runTest {
            massa().forEach { lancamentos.salvar(it) }
            lancamentos.excluir("l7")
            val ativos = lancamentos.observarTodos().first()
            val periodos = listOf(Periodo.TODOS, Periodo(0, 2026), Periodo(3, 2026), Periodo(2, 2028), Periodo(12, 2025), Periodo(6, 2030))
            periodos.forEach { p ->
                assertEquals(ResumoPeriodo.calcular(ativos, p), resumos.observarResumo(p).first(), "resumo ${p.rotulo()}")
                assertEquals(GraficoDoPeriodo.deLancamentos(ativos, p), resumos.observarGrafico(p).first(), "gráfico ${p.rotulo()}")
                assertEquals(DespesasPorForma.calcular(ativos, p), resumos.observarDespesasPorForma(p).first(), "formas ${p.rotulo()}")
                assertEquals(
                    RankingCategorias.despesasPorCategoria(ativos, p, categorias),
                    resumos.observarDespesasPorCategoria(p).first(),
                    "categorias ${p.rotulo()}",
                )
            }
            assertEquals(ativos.map { it.data.year }.distinct().sortedDescending(), resumos.observarAnosComDados().first())
        }

    @Test
    fun `por conta e saldo atual em SQL coincidem com o dominio (T113)`() =
        runTest {
            val contaA = Conta("a", "Conta a", TipoConta.CORRENTE, saldoInicial = Money(-1_234), cor = 0, icone = "banco")
            val contaB = Conta("b", "Conta b", TipoConta.CORRENTE, cor = 0, icone = "banco")
            CadastroRepositoryImpl(db, MetadadosFake()).salvarConta(contaA)
            massa().forEach { lancamentos.salvar(it) }
            lancamentos.excluir("l7")
            val ativos = lancamentos.observarTodos().first()
            val contas = ResumoContasRepositoryImpl(db)
            listOf(Periodo.TODOS, Periodo(0, 2026), Periodo(3, 2026), Periodo(2, 2028), Periodo(6, 2030)).forEach { p ->
                assertEquals(ResumoPorConta.calcular(ativos, p), contas.observarResumoPorConta(p).first(), "por conta ${p.rotulo()}")
            }
            listOf(LocalDate(2024, 1, 1), LocalDate(2026, 3, 10), LocalDate(2026, 3, 31), LocalDate(2030, 1, 1)).forEach { hoje ->
                assertEquals(
                    mapOf("a" to SaldoConta.calcular(contaA, ativos, hoje), "b" to SaldoConta.calcular(contaB, ativos, hoje)),
                    contas.observarSaldos(hoje).first(),
                    "saldo em $hoje",
                )
            }
        }

    @Test
    fun `despesas por grupo e por subcategoria em SQL coincidem com o dominio (US6)`() =
        runTest {
            val r = Random(7)
            massa().forEachIndexed { i, l ->
                val sub = if (i % 3 == 0) null else "s${i % 4}"
                lancamentos.salvar(l.copy(grupoId = "g${r.nextInt(3)}", subcategoriaId = sub))
            }
            val ativos = lancamentos.observarTodos().first()
            listOf(Periodo.TODOS, Periodo(0, 2026), Periodo(3, 2026)).forEach { p ->
                assertEquals(DinheiroGuardado.calcular(ativos, p, contas), resumos.observarGuardado(p).first(), "guardado ${p.rotulo()}")
                assertEquals(Regra503020.despesasPorGrupo(ativos, p), resumos.observarDespesasPorGrupo(p).first(), "grupos ${p.rotulo()}")
                categorias.forEach { c ->
                    assertEquals(
                        DetalheCategoria.despesasPorSubcategoria(ativos, p, c.id),
                        resumos.observarDespesasPorSubcategoria(p, c.id).first(),
                        "subcategorias de ${c.nome} em ${p.rotulo()}",
                    )
                }
            }
        }

    @Test
    fun `sem lancamentos o resumo e zero e nao ha grafico`() =
        runTest {
            assertEquals(0, resumos.observarResumo(Periodo.TODOS).first().quantidade)
            assertNull(resumos.observarGrafico(Periodo.TODOS).first())
            assertEquals(emptyList(), resumos.observarAnosComDados().first())
        }
}
