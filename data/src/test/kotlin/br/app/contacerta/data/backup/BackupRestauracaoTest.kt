package br.app.contacerta.data.backup

import androidx.test.core.app.ApplicationProvider
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.DatabaseFactory
import br.app.contacerta.data.repo.CadastroRepositoryImpl
import br.app.contacerta.data.repo.LancamentoRepositoryImpl
import br.app.contacerta.data.testutil.MetadadosFake
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.domain.model.TipoLancamento
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** T149 — formato `.contacerta`, validação antes de gravar e restauração (substituir e mesclar). */
@RunWith(RobolectricTestRunner::class)
class BackupRestauracaoTest {
    private lateinit var origem: Aparelho
    private lateinit var destino: Aparelho

    inner class Aparelho(
        nome: String,
    ) {
        val meta = MetadadosFake(1_000, nome)
        val db: ContaCertaDatabase = DatabaseFactory.emMemoria(ApplicationProvider.getApplicationContext())
        val cadastros = CadastroRepositoryImpl(db, meta)
        val lancamentos = LancamentoRepositoryImpl(db, meta)
        val writer = BackupWriter(db, "1.0.0", { 1_773_163_800_000L }, iteracoes = 1_000)
        val restaurar = RestaurarBackup(db, meta)

        suspend fun backup(senha: String? = null): ByteArray =
            ByteArrayOutputStream().also {
                writer.gerar(it, senha?.toCharArray())
            }.toByteArray()

        suspend fun ativos() = lancamentos.observarTodos().first()

        suspend fun saida(
            id: String,
            descricao: String,
            centavos: Long,
            conta: String = "Nubank",
        ) {
            val c = cadastros.observarContas().first().first { it.nome == conta }.id
            val cat = cadastros.observarCategorias().first().first { it.nome == "Alimentação" }.id
            val g = cadastros.observarGrupos().first().first { it.nome == "Necessidades" }.id
            lancamentos.salvar(
                Lancamento(id, LocalDate(2026, 3, 10), TipoLancamento.SAIDA, c, null, descricao, cat, null, g, saida = Money(centavos)),
            )
        }
    }

    @Before
    fun setUp() {
        origem = Aparelho("origem")
        destino = Aparelho("destino")
    }

    @After
    fun tearDown() {
        origem.db.close()
        destino.db.close()
    }

    private suspend fun prepararOrigem() {
        origem.cadastros.carregarListaSugerida()
        origem.saida("l1", "Mercado", 48_730)
        origem.saida("l2", "Padaria", 1_250)
        origem.saida("l3", "Excluído", 999)
        origem.lancamentos.excluir("l3")
        val contaA = origem.cadastros.observarContas().first().first { it.nome == "Nubank" }.id
        val contaB = origem.cadastros.observarContas().first().first { it.nome == "Inter" }.id
        val cats = origem.cadastros.observarCategorias().first()
        val grupo = origem.cadastros.observarGrupos().first().first { it.nome == "Transferência" }.id
        val base =
            Lancamento(
                "ts",
                LocalDate(2026, 3, 11),
                TipoLancamento.TRANSFERENCIA,
                contaA,
                contaB,
                "Reserva",
                cats.first { it.nome == "TRANSF SAIDA" }.id,
                null,
                grupo,
                transferenciaId = "t1",
            )
        origem.lancamentos.salvarTransferencia(
            base.copy(transfSaida = Money(10_000)),
            base.copy(
                id = "te",
                contaId = contaB,
                contaVinculadaId = contaA,
                categoriaId = cats.first { it.nome == "TRANSF ENTRADA" }.id,
                transfEntrada = Money(10_000),
            ),
        )
    }

    private fun entradas(zip: ByteArray): Map<String, String> {
        val m = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(zip)).use { z ->
            generateSequence { z.nextEntry }.forEach {
                m[it.name] =
                    z.readBytes().decodeToString()
            }
        }
        return m
    }

    @Test
    fun `manifesto aberto sem dados financeiros e dados cifrados com senha`() =
        runTest {
            prepararOrigem()
            val aberto = entradas(origem.backup())
            assertEquals(setOf("manifest.json", "data.json"), aberto.keys)
            val manifesto = Json.parseToJsonElement(aberto.getValue("manifest.json")).jsonObject
            assertEquals("\"contacerta-backup\"", manifesto["formato"].toString())
            assertEquals("false", manifesto["cifrado"].toString())
            assertFalse("kdf" in manifesto)
            assertFalse(aberto.getValue("manifest.json").contains("Mercado"))
            assertTrue(aberto.getValue("data.json").contains("Mercado"))

            val cifrado = entradas(origem.backup("senha-forte"))
            assertEquals(setOf("manifest.json", "data.bin"), cifrado.keys)
            val m2 = origem.restaurar.lerManifesto(ByteArrayInputStream(origem.backup("senha-forte")))
            assertTrue(m2.cifrado)
            assertEquals("PBKDF2-HMAC-SHA256", m2.kdf?.algoritmo)
            assertEquals(4, m2.contagens["lancamentos"], "l1, l2 e os dois lados da transferência")
        }

    @Test
    fun `ida e volta em banco limpo gera banco equivalente`() =
        runTest {
            prepararOrigem()
            val lido = destino.restaurar.ler(ByteArrayInputStream(origem.backup("senha-forte")), "senha-forte".toCharArray())
            assertFalse(destino.restaurar.temDados())
            destino.restaurar.aplicar(lido.conteudo, ModoRestauracao.SUBSTITUIR)

            assertEquals(origem.ativos().map { it.id to it.saida }.toSet(), destino.ativos().map { it.id to it.saida }.toSet())
            assertEquals(
                origem.cadastros.observarContas().first().map {
                    it.id
                }.toSet(),
                destino.cadastros.observarContas().first().map { it.id }.toSet(),
            )
            assertEquals(2, destino.lancamentos.obterTransferencia("t1").size)
            assertNotNull(destino.db.lancamentoDao().obter("l3")?.deletedAt, "tombstone restaurado")
            assertTrue(destino.db.syncDao().observarPendentes().first() > 0, "restauração é sincronizada")
        }

    @Test
    fun `senha errada ou ausente nao altera nada`() =
        runTest {
            prepararOrigem()
            val arquivo = origem.backup("senha-forte")
            assertFailsWith<SenhaNecessariaException> { destino.restaurar.ler(ByteArrayInputStream(arquivo), null) }
            assertFailsWith<SenhaIncorretaException> { destino.restaurar.ler(ByteArrayInputStream(arquivo), "outra-senha".toCharArray()) }
            assertFalse(destino.restaurar.temDados())
        }

    @Test
    fun `arquivo que nao e backup, versao nova e conteudo inconsistente sao recusados`() =
        runTest {
            prepararOrigem()

            fun zip(vararg itens: Pair<String, String>) =
                ByteArrayOutputStream().also { o ->
                    ZipOutputStream(o).use { z ->
                        itens.forEach { (n, t) ->
                            z.putNextEntry(ZipEntry(n))
                            z.write(t.toByteArray())
                            z.closeEntry()
                        }
                    }
                }.toByteArray()
            val r = destino.restaurar

            fun motivo(bytes: ByteArray) = assertFailsWith<BackupInvalidoException> { r.ler(ByteArrayInputStream(bytes), null) }.motivo

            assertEquals(MotivoBackupInvalido.NAO_E_BACKUP, motivo("não é zip".toByteArray()))
            assertEquals(MotivoBackupInvalido.NAO_E_BACKUP, motivo(zip("outro.txt" to "x")))
            val dados = entradas(origem.backup()).getValue("data.json")
            val manifesto = entradas(origem.backup()).getValue("manifest.json")
            assertEquals(
                MotivoBackupInvalido.VERSAO_NOVA,
                motivo(
                    zip(
                        "manifest.json" to manifesto.replace("\"versao_formato\":1", "\"versao_formato\":9"),
                        "data.json" to dados,
                    ),
                ),
            )
            // Lançamento apontando para uma conta que não está no backup.
            val contaNubank = origem.cadastros.observarContas().first().first { it.nome == "Nubank" }.id
            assertEquals(
                MotivoBackupInvalido.CONTEUDO_INVALIDO,
                motivo(
                    zip(
                        "manifest.json" to manifesto,
                        "data.json" to dados.replace("\"conta_id\":\"$contaNubank\"", "\"conta_id\":\"inexistente\""),
                    ),
                ),
            )
            // Valor negativo.
            assertEquals(
                MotivoBackupInvalido.CONTEUDO_INVALIDO,
                motivo(
                    zip(
                        "manifest.json" to manifesto,
                        "data.json" to dados.replace("\"saida\":48730", "\"saida\":-1"),
                    ),
                ),
            )
        }

    @Test
    fun `substituir tudo exclui o que nao esta no backup como tombstone sincronizavel`() =
        runTest {
            prepararOrigem()
            val arquivo = origem.backup()
            destino.cadastros.carregarListaSugerida()
            destino.cadastros.salvarConta(Conta("cx", "Só no destino", TipoConta.CARTEIRA, cor = 0, icone = "carteira"))
            destino.saida("d1", "Só no destino", 100)
            destino.db.syncDao().marcarTudoParaEnvio()
            assertTrue(destino.restaurar.temDados())

            destino.restaurar.aplicar(destino.restaurar.ler(ByteArrayInputStream(arquivo), null).conteudo, ModoRestauracao.SUBSTITUIR)

            assertEquals(origem.ativos().map { it.id }.toSet(), destino.ativos().map { it.id }.toSet())
            val d1 = destino.db.lancamentoDao().obter("d1")!!
            assertNotNull(d1.deletedAt)
            assertTrue(d1.dirty)
            assertTrue(destino.cadastros.observarContas().first().none { it.nome == "Só no destino" })
            assertEquals(origem.cadastros.observarContas().first().size, destino.cadastros.observarContas().first().size)
        }

    @Test
    fun `mesclar acrescenta so os ausentes e mescla cadastros pelo nome`() =
        runTest {
            prepararOrigem()
            val arquivo = origem.backup()
            destino.cadastros.carregarListaSugerida() // mesmos nomes, ids diferentes
            destino.saida("d1", "Mercado", 48_730) // igual a l1 (mesma dedupe_key)
            destino.saida("d2", "Feira", 3_000)

            val r = destino.restaurar.aplicar(destino.restaurar.ler(ByteArrayInputStream(arquivo), null).conteudo, ModoRestauracao.MESCLAR)

            assertEquals(3, r.lancamentosGravados, "l2 e o par da transferência")
            assertEquals(1, r.lancamentosIgnorados, "l1 já existia")
            val ativos = destino.ativos()
            assertEquals(setOf("d1", "d2", "l2"), ativos.filter { it.transferenciaId == null }.map { it.id }.toSet())
            assertEquals(10, destino.cadastros.observarContas().first().size, "contas mescladas pelo nome, sem duplicar")
            val nubank = destino.cadastros.observarContas().first().first { it.nome == "Nubank" }.id
            assertEquals(nubank, ativos.first { it.id == "l2" }.contaId, "reapontado para a conta do aparelho")
            assertTrue(destino.db.lancamentoDao().obter("l3") == null, "excluídos do backup não entram na mescla")
        }
}
