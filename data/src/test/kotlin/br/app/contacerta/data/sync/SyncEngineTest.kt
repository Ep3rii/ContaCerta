package br.app.contacerta.data.sync

import androidx.test.core.app.ApplicationProvider
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.DatabaseFactory
import br.app.contacerta.data.repo.CadastroRepositoryImpl
import br.app.contacerta.data.repo.LancamentoRepositoryImpl
import br.app.contacerta.data.testutil.MetadadosFake
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoLancamento
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** T133 — SyncEngine com remoto falso: push/pull, lotes, dirty, mescla por nome, pares, LWW, tombstone e cursores. */
@RunWith(RobolectricTestRunner::class)
class SyncEngineTest {
    private val remoto = RemotoFalso()
    private lateinit var a: Aparelho
    private lateinit var b: Aparelho

    /** Um aparelho simulado: banco próprio, relógio e device_id próprios, mesmo remoto. */
    inner class Aparelho(
        nome: String,
        inicio: Long,
    ) {
        val meta = MetadadosFake(inicio, nome)
        val db: ContaCertaDatabase = DatabaseFactory.emMemoria(ApplicationProvider.getApplicationContext())
        val cadastros = CadastroRepositoryImpl(db, meta)
        val lancamentos = LancamentoRepositoryImpl(db, meta)
        val sync = SyncEngine(db, remoto, meta)

        suspend fun contas() = cadastros.observarContas().first()

        suspend fun ativos() = lancamentos.observarTodos().first()

        suspend fun pendentes() = db.syncDao().observarPendentes().first()
    }

    @Before
    fun setUp() {
        a = Aparelho("aparelho-a", 1_000)
        b = Aparelho("aparelho-b", 500_000)
    }

    @After
    fun tearDown() {
        a.db.close()
        b.db.close()
    }

    private suspend fun Aparelho.saida(
        id: String,
        descricao: String,
        valor: Long,
        contaInformada: String? = null,
    ): Lancamento {
        val conta = contaInformada ?: contas().first { it.nome == "Nubank" }.id
        val categoria = cadastros.observarCategorias().first().first { it.nome == "Alimentação" }
        val grupo = cadastros.observarGrupos().first().first { it.nome == "Necessidades" }
        val l =
            Lancamento(
                id,
                LocalDate(2026, 3, 10),
                TipoLancamento.SAIDA,
                conta,
                null,
                descricao,
                categoria.id,
                null,
                grupo.id,
                saida = Money(valor),
            )
        lancamentos.salvar(l)
        return l
    }

    @Test
    fun `lista sugerida nos dois aparelhos converge sem duplicar e reaponta os lancamentos`() =
        runTest {
            a.cadastros.carregarListaSugerida()
            b.cadastros.carregarListaSugerida()
            a.saida("la", "Mercado", 100)
            b.saida("lb", "Padaria", 200)

            assertEquals(ResultadoSync.Sucesso, a.sync.sincronizar())
            assertEquals(0, a.pendentes(), "tudo enviado")
            assertEquals(ResultadoSync.Sucesso, b.sync.sincronizar())
            assertEquals(ResultadoSync.Sucesso, a.sync.sincronizar())

            assertEquals(10, remoto.registros(TabelaSync.CONTAS).count { it["deleted_at"].toString() == "null" })
            assertEquals(a.contas().map { it.id }.sorted(), b.contas().map { it.id }.sorted(), "mesmos ids nos dois aparelhos")
            val nubankA = a.contas().single { it.nome == "Nubank" }.id
            assertEquals(setOf("la", "lb"), a.ativos().map { it.id }.toSet())
            assertEquals(setOf("la", "lb"), b.ativos().map { it.id }.toSet())
            assertTrue(b.ativos().all { it.contaId == nubankA }, "lançamento de B reapontado para a conta da nuvem")
            assertEquals(22, b.cadastros.observarCategorias().first().size)
        }

    @Test
    fun `lotes de 500 e pares de transferencia no mesmo lote`() =
        runTest {
            a.cadastros.carregarListaSugerida()
            val contas = a.contas()
            val nubank = contas.first { it.nome == "Nubank" }
            val inter = contas.first { it.nome == "Inter" }
            repeat(1_199) { a.saida("l$it", "Item $it", 100L + it) }
            val cats = a.cadastros.observarCategorias().first()
            val grupo = a.cadastros.observarGrupos().first().first { it.nome == "Transferência" }
            val base =
                Lancamento(
                    "ts",
                    LocalDate(2026, 3, 11),
                    TipoLancamento.TRANSFERENCIA,
                    inter.id,
                    nubank.id,
                    "Reserva",
                    cats.first {
                        it.nome ==
                            "TRANSF SAIDA"
                    }.id,
                    null,
                    grupo.id,
                    transferenciaId = "t1",
                )
            a.lancamentos.salvarTransferencia(
                base.copy(transfSaida = Money(500)),
                base.copy(
                    id = "te",
                    contaId = nubank.id,
                    contaVinculadaId = inter.id,
                    categoriaId =
                        cats.first {
                            it.nome ==
                                "TRANSF ENTRADA"
                        }.id,
                    transfEntrada = Money(500),
                ),
            )
            assertEquals(ResultadoSync.Sucesso, a.sync.sincronizar())
            val lotes = remoto.envios.filter { it.first == TabelaSync.LANCAMENTOS }.map { it.second }
            assertTrue(lotes.all { it.size <= SyncEngine.LOTE + 1 }, "lotes de até 500 (+ o par)")
            assertEquals(1_201, remoto.registros(TabelaSync.LANCAMENTOS).size)
            assertTrue(
                lotes.any { lote -> lote.map { it["id"]!!.jsonPrimitive.content }.containsAll(listOf("ts", "te")) },
                "os dois lados da transferência no mesmo lote",
            )
            b.sync.sincronizar()
            assertEquals(1_201, b.ativos().size)
            assertEquals(2, b.lancamentos.obterTransferencia("t1").size)
        }

    @Test
    fun `alteracao durante o envio continua pendente`() =
        runTest {
            a.cadastros.carregarListaSugerida()
            val l = a.saida("l1", "Mercado", 100)
            remoto.aoEnviar = { tabela ->
                if (tabela == TabelaSync.LANCAMENTOS) {
                    remoto.aoEnviar = {}
                    a.lancamentos.salvar(l.copy(descricao = "Mercado editado"))
                }
            }
            a.sync.sincronizar()
            // A versão enviada era a antiga: o registro não foi marcado como enviado e subiu de novo no lote seguinte.
            val enviados =
                remoto.envios.filter {
                    it.first == TabelaSync.LANCAMENTOS
                }.flatMap { it.second }.map { it["descricao"]!!.jsonPrimitive.content }
            assertEquals(listOf("Mercado", "Mercado editado"), enviados)
            assertEquals("Mercado editado", remoto.registros(TabelaSync.LANCAMENTOS).single()["descricao"]!!.jsonPrimitive.content)
            assertEquals(0, a.pendentes())
            b.sync.sincronizar()
            assertEquals("Mercado editado", b.lancamentos.obter("l1")!!.descricao)
        }

    @Test
    fun `ultima alteracao vence nos dois aparelhos`() =
        runTest {
            a.cadastros.carregarListaSugerida()
            val l = a.saida("l1", "Original", 100)
            a.sync.sincronizar()
            b.sync.sincronizar()
            a.lancamentos.salvar(l.copy(descricao = "Editado em A"))
            // B edita depois (relógio de B está à frente).
            b.lancamentos.salvar(b.lancamentos.obter("l1")!!.copy(descricao = "Editado em B"))
            a.sync.sincronizar()
            b.sync.sincronizar()
            a.sync.sincronizar()
            assertEquals("Editado em B", a.lancamentos.obter("l1")!!.descricao)
            assertEquals("Editado em B", b.lancamentos.obter("l1")!!.descricao)
        }

    @Test
    fun `exclusao nunca e revertida por edicao posterior em outro aparelho`() =
        runTest {
            a.cadastros.carregarListaSugerida()
            val l = a.saida("l1", "Original", 100)
            a.sync.sincronizar()
            b.sync.sincronizar()
            a.lancamentos.excluir("l1")
            b.lancamentos.salvar(b.lancamentos.obter("l1")!!.copy(descricao = "Editado em B"))
            b.sync.sincronizar()
            a.sync.sincronizar()
            b.sync.sincronizar()
            assertNull(a.lancamentos.obter("l1"))
            assertNull(b.lancamentos.obter("l1"), "o tombstone de A vence a edição de B")
            assertNotNull(remoto.registros(TabelaSync.LANCAMENTOS).single()["deleted_at"]?.jsonPrimitive?.content)
            assertEquals(l.id, "l1")
        }

    @Test
    fun `cursores evitam receber de novo o que ja foi aplicado`() =
        runTest {
            a.cadastros.carregarListaSugerida()
            a.sync.sincronizar()
            remoto.recebidos.clear()
            a.sync.sincronizar()
            assertTrue(remoto.recebidos.all { it.second == 0 }, "nada novo")
            b.sync.sincronizar()
            remoto.recebidos.clear()
            a.saida("novo", "Novo", 1)
            a.sync.sincronizar()
            b.sync.sincronizar(apenasPull = true)
            assertEquals(1, remoto.recebidos.filter { it.first == TabelaSync.LANCAMENTOS }.sumOf { it.second } - 1)
            assertNotNull(b.lancamentos.obter("novo"))
        }

    @Test
    fun `sem rede e sessao expirada viram codigos no log e nada se perde`() =
        runTest {
            a.cadastros.carregarListaSugerida()
            remoto.semRede = true
            assertEquals(ResultadoSync.Falha(SyncEngine.CODIGO_SEM_REDE), a.sync.sincronizar())
            assertTrue(a.pendentes() > 0)
            remoto.semRede = false
            remoto.sessaoExpirada = true
            assertEquals(ResultadoSync.Falha(SyncEngine.CODIGO_SESSAO), a.sync.sincronizar())
            remoto.sessaoExpirada = false
            assertEquals(ResultadoSync.Sucesso, a.sync.sincronizar())
            val log = a.db.syncDao().observarLog().first()
            assertEquals(listOf("SUCESSO", "ERRO", "ERRO"), log.map { it.resultado })
            assertEquals(listOf(null, SyncEngine.CODIGO_SESSAO, SyncEngine.CODIGO_SEM_REDE), log.map { it.codigoErro })
        }

    @Test
    fun `primeiro login marca tudo para envio e o log guarda no maximo 50 linhas`() =
        runTest {
            a.cadastros.carregarListaSugerida()
            a.sync.sincronizar()
            assertEquals(0, a.pendentes())
            a.db.syncDao().marcarTudoParaEnvio()
            assertTrue(a.pendentes() >= 41)
            repeat(60) { a.sync.sincronizar() }
            assertEquals(50, a.db.syncDao().observarLog().first().size)
        }
}
