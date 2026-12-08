package br.app.contacerta.ui.seguranca

import android.content.Context
import androidx.fragment.app.FragmentActivity
import androidx.test.core.app.ApplicationProvider
import br.app.contacerta.arquivos.ArquivoEscolhido
import br.app.contacerta.arquivos.ArquivosDoAparelho
import br.app.contacerta.data.arquivonuvem.VinculoNuvem
import br.app.contacerta.data.arquivonuvem.VinculoRepository
import br.app.contacerta.data.backup.BackupWriter
import br.app.contacerta.data.backup.RestaurarBackup
import br.app.contacerta.data.db.DatabaseFactory
import br.app.contacerta.data.escrita.MetadadosEscrita
import br.app.contacerta.data.repo.ApagarDadosLocais
import br.app.contacerta.data.sync.ProvedorAuth
import br.app.contacerta.data.sync.SessaoNuvem
import br.app.contacerta.di.Agora
import br.app.contacerta.seguranca.Autenticador
import br.app.contacerta.testutil.PreferenciasRepositoryFake
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDateTime
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A proteção escolhida para o backup nunca se perde em silêncio entre o diálogo e o seletor de arquivos. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class SegurancaViewModelTest {
    private val db = DatabaseFactory.emMemoria(ApplicationProvider.getApplicationContext())
    private val gravado = ByteArrayOutputStream()
    private val arquivos =
        object : ArquivosDoAparelho {
            override suspend fun copiarParaCache(uri: String): ArquivoEscolhido = error("não usado")

            override suspend fun abrirSaida(uri: String) = gravado

            override fun novoArquivoParaCompartilhar(nome: String): File = error("não usado")

            override fun uriParaCompartilhar(arquivo: File): String = error("não usado")

            override fun descartar(arquivo: ArquivoEscolhido) = Unit
        }
    private val meta =
        object : MetadadosEscrita {
            override fun agora() = 1L

            override suspend fun deviceId() = "teste"
        }
    private val provedor =
        object : ProvedorAuth {
            override val disponivel = false
            override val sessao = flowOf<SessaoNuvem>(SessaoNuvem.Desconectado)

            override suspend fun enviarCodigo(email: String) = Unit

            override suspend fun verificarCodigo(
                email: String,
                codigo: String,
            ) = Unit

            override suspend fun entrarComGoogle(
                idToken: String,
                nonceBruto: String,
            ) = Unit

            override suspend fun sair() = Unit

            override suspend fun encerrarSessaoLocal() = Unit

            override suspend fun excluirConta() = Unit
        }
    private val vinculos =
        object : VinculoRepository {
            override suspend fun obter(): VinculoNuvem? = null

            override suspend fun salvar(vinculo: VinculoNuvem) = Unit

            override suspend fun apagar() = Unit
        }
    private val autenticador =
        object : Autenticador {
            override fun disponivel(contexto: Context) = true

            override fun autenticar(
                activity: FragmentActivity,
                aoConcluir: (Boolean) -> Unit,
            ) = Unit
        }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun vm(): SegurancaViewModel {
        val prefs = PreferenciasRepositoryFake()
        return SegurancaViewModel(
            prefs,
            BackupWriter(db, "teste", iteracoes = 1_000),
            RestaurarBackup(db, meta),
            ApagarDadosLocais(db, prefs, provedor, vinculos),
            arquivos,
            Agora { LocalDateTime(2026, 12, 8, 1, 0) },
            autenticador,
        )
    }

    private suspend fun SegurancaViewModel.gerarEEsperar(): AvisoSeguranca {
        gerarBackup("content://x")
        return aviso.first { it != null }!!
    }

    @Test
    fun `backup com senha sai cifrado`() =
        runBlocking {
            val vm = vm()
            vm.prepararBackup("senha-forte")
            assertEquals(AvisoSeguranca.BACKUP_SALVO, vm.gerarEEsperar())
            assertTrue(RestaurarBackup(db, meta).lerManifesto(gravado.toByteArray().inputStream()).cifrado)
        }

    @Test
    fun `sem a escolha da protecao nada e gravado`() =
        runBlocking {
            assertEquals(AvisoSeguranca.BACKUP_ERRO, vm().gerarEEsperar())
            assertEquals(0, gravado.size())
        }
}
