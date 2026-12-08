package br.app.contacerta.data.arquivonuvem

import androidx.test.core.app.ApplicationProvider
import br.app.contacerta.data.backup.BackupWriter
import br.app.contacerta.data.backup.ModoRestauracao
import br.app.contacerta.data.backup.RestaurarBackup
import br.app.contacerta.data.backup.SenhaIncorretaException
import br.app.contacerta.data.db.DatabaseFactory
import br.app.contacerta.data.repo.CadastroRepositoryImpl
import br.app.contacerta.data.testutil.MetadadosFake
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Spec 002, fatia "criar o arquivo": US1-1, US4-1, FR-003, FR-005 e FR-014. */
@RunWith(RobolectricTestRunner::class)
class SincronizacaoArquivoTest {
    private val db = DatabaseFactory.emMemoria(ApplicationProvider.getApplicationContext())
    private val meta = MetadadosFake(1_000, "a")
    private val cadastros = CadastroRepositoryImpl(db, meta)
    private val restaurar = RestaurarBackup(db, meta)
    private val arquivo = ArquivoFalso()
    private val vinculos = VinculoEmMemoria()
    private var agora = 1_000L
    private val sync = SincronizacaoArquivo(db, meta, BackupWriter(db, "teste"), restaurar, arquivo, vinculos, { agora }, 1_000)

    @After
    fun tearDown() = db.close()

    private suspend fun criar() = sync.criar("content://drive/1", "senha-forte")

    @Test
    fun `criar grava tudo cifrado e liga o aparelho sem guardar a senha`() =
        runTest {
            cadastros.carregarListaSugerida()
            val v = assertIs<ResultadoArquivo.Ok>(criar()).vinculo
            assertEquals("Google Drive", v.servico)
            assertEquals(v, vinculos.obter())
            assertFalse("senha-forte" in v.toString())
            assertTrue("content://drive/1" in arquivo.acessos)

            val lido = restaurar.ler(arquivo.conteudo.inputStream(), "senha-forte".toCharArray())
            assertEquals(10, lido.conteudo.contas.size)
            assertTrue(lido.manifesto.contagens.isEmpty(), "nem as contagens ficam abertas")
            assertFailsWith<SenhaIncorretaException> { restaurar.ler(arquivo.conteudo.inputStream(), "outra-senha".toCharArray()) }
        }

    @Test
    fun `o arquivo tambem pode ser aberto como backup em outro aparelho`() =
        runTest {
            cadastros.carregarListaSugerida()
            criar()
            val outro = DatabaseFactory.emMemoria(ApplicationProvider.getApplicationContext())
            val r = RestaurarBackup(outro, MetadadosFake(5_000, "b"))
            r.aplicar(r.ler(arquivo.conteudo.inputStream(), "senha-forte".toCharArray()).conteudo, ModoRestauracao.SUBSTITUIR)
            assertEquals(10, CadastroRepositoryImpl(outro, meta).observarContas().first().size)
            outro.close()
        }

    @Test
    fun `atualizar grava os dados novos com a mesma senha`() =
        runTest {
            criar()
            val primeiro = arquivo.conteudo
            cadastros.carregarListaSugerida()
            agora = 2_000
            assertEquals(2_000, assertIs<ResultadoArquivo.Ok>(sync.atualizar()).vinculo.ultimaGravacao)
            assertFalse(primeiro.contentEquals(arquivo.conteudo))
            assertEquals(10, restaurar.ler(arquivo.conteudo.inputStream(), "senha-forte".toCharArray()).conteudo.contas.size)
        }

    @Test
    fun `servico que nao mantem o acesso, sem espaco ou que corrompe e recusado`() =
        runTest {
            arquivo.mantemAcesso = false
            assertEquals(ResultadoArquivo.AcessoNaoMantido, criar())
            arquivo.mantemAcesso = true
            arquivo.falhaAoGravar = true
            assertEquals(ResultadoArquivo.Falha, criar())
            arquivo.falhaAoGravar = false
            arquivo.estragar = true
            assertEquals(ResultadoArquivo.Falha, criar())
            assertNull(vinculos.obter())
            assertTrue(arquivo.acessos.isEmpty(), "acesso devolvido")
        }

    @Test
    fun `falha ao atualizar mantem o vinculo e a data anterior`() =
        runTest {
            criar()
            agora = 2_000
            arquivo.falhaAoGravar = true
            assertIs<ResultadoArquivo.GravacaoPendente>(sync.atualizar())
            assertEquals(1_000, vinculos.obter()?.ultimaGravacao)
        }

    @Test
    fun `desligar mantem o arquivo e solta o acesso`() =
        runTest {
            criar()
            sync.desligar()
            assertNull(vinculos.obter())
            assertTrue(arquivo.acessos.isEmpty())
            assertTrue(arquivo.conteudo.isNotEmpty())
            assertEquals(ResultadoArquivo.Falha, sync.atualizar())
        }
}
