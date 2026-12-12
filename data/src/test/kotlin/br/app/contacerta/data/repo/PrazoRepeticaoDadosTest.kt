package br.app.contacerta.data.repo

import androidx.test.core.app.ApplicationProvider
import br.app.contacerta.data.backup.BackupWriter
import br.app.contacerta.data.backup.RestaurarBackup
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.DatabaseFactory
import br.app.contacerta.data.sync.CodecSync
import br.app.contacerta.data.testutil.MetadadosFake
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoLancamento
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** O prazo e a série da repetição passam pelo banco, pela sincronização e pelo backup (spec 014, FR-002; spec 021). */
@RunWith(RobolectricTestRunner::class)
class PrazoRepeticaoDadosTest {
    private val meta = MetadadosFake(1_000, "a")
    private val db: ContaCertaDatabase = DatabaseFactory.emMemoria(ApplicationProvider.getApplicationContext())
    private val cadastros = CadastroRepositoryImpl(db, meta)
    private val lancamentos = LancamentoRepositoryImpl(db, meta)

    @After
    fun fechar() = db.close()

    private suspend fun contrato(): Lancamento {
        cadastros.carregarListaSugerida()
        val l =
            Lancamento(
                "c1",
                LocalDate(2027, 1, 10),
                TipoLancamento.ENTRADA,
                cadastros.observarContas().first().first().id,
                descricao = "Contrato",
                categoriaId = cadastros.observarCategorias().first().first().id,
                grupoId = cadastros.observarGrupos().first().first().id,
                entrada = Money(3_000_00),
                repetirDia = 10,
                repetirAte = LocalDate(2027, 6, 30),
                serieId = "s1",
            )
        lancamentos.salvar(l)
        return l
    }

    @Test
    fun `prazo volta igual do banco, da sincronizacao e do backup`() =
        runTest {
            val l = contrato()
            assertEquals(l, lancamentos.obter("c1"))
            val entidade = db.lancamentoDao().obter("c1")!!
            val json = JsonObject(CodecSync.json(entidade) + ("revision" to JsonPrimitive(1)))
            assertEquals("2027-06-30", (json["repetir_ate"] as JsonPrimitive).content)
            assertEquals(entidade.copy(dirty = false, serverRevision = 1), CodecSync.lancamento(json))
            val backup = ByteArrayOutputStream().also { BackupWriter(db, "teste").gerar(it, null) }.toByteArray()
            val lido = RestaurarBackup(db, meta).ler(backup.inputStream(), null).conteudo
            assertEquals(entidade.repetirAte, lido.lancamentos.single { it.id == "c1" }.repetirAte)
            // Spec 021: o id da série também vai e volta.
            assertEquals("s1", (json["serie_id"] as JsonPrimitive).content)
            assertEquals("s1", lido.lancamentos.single { it.id == "c1" }.serieId)
            assertEquals(listOf(l), lancamentos.obterSerie("s1"))
        }

    @Test
    fun `registro de versao antiga, sem prazo, repete sem fim`() =
        runTest {
            contrato()
            val semPrazo = JsonObject(CodecSync.json(db.lancamentoDao().obter("c1")!!) + ("revision" to JsonPrimitive(1)) - "repetir_ate")
            val lido = CodecSync.lancamento(semPrazo)
            assertEquals(10, lido.repetirDia)
            assertNull(lido.repetirAte)
        }
}
