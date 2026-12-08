package br.app.contacerta.data.repo

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.test.core.app.ApplicationProvider
import br.app.contacerta.data.arquivonuvem.VinculoEmMemoria
import br.app.contacerta.data.arquivonuvem.VinculoNuvem
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.DatabaseFactory
import br.app.contacerta.data.db.entity.SyncCursorEntity
import br.app.contacerta.data.prefs.PreferenciasRepositoryImpl
import br.app.contacerta.data.sync.ExcluirContaRepository
import br.app.contacerta.data.sync.FalhaRemotaException
import br.app.contacerta.data.sync.ProvedorAuthFalso
import br.app.contacerta.data.sync.ResultadoExclusao
import br.app.contacerta.data.sync.SessaoExpiradaException
import br.app.contacerta.data.sync.SessaoNuvem
import br.app.contacerta.data.testutil.MetadadosFake
import br.app.contacerta.domain.model.Tema
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** T153 — "Apagar todos os dados deste aparelho" (FR-035a) e "Excluir minha conta" (FR-035, só apaga após 200). */
@RunWith(RobolectricTestRunner::class)
class ApagarDadosLocaisTest {
    private lateinit var db: ContaCertaDatabase
    private lateinit var prefs: PreferenciasRepositoryImpl
    private val provedor = ProvedorAuthFalso()
    private val vinculos = VinculoEmMemoria()
    private lateinit var apagar: ApagarDadosLocais

    @Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = DatabaseFactory.emMemoria(ctx)
        prefs = PreferenciasRepositoryImpl(PreferenceDataStoreFactory.create { ctx.preferencesDataStoreFile("t-${UUID.randomUUID()}") })
        apagar = ApagarDadosLocais(db, prefs, provedor, vinculos)
    }

    @After
    fun tearDown() = db.close()

    private suspend fun comDados(): String {
        CadastroRepositoryImpl(db, MetadadosFake(1, "a")).carregarListaSugerida()
        db.syncDao().gravarCursor(SyncCursorEntity("contas", 9))
        prefs.atualizar { it.copy(tema = Tema.ESCURO, ocultarValores = true, bloqueioAtivo = true, primeiraAberturaConcluida = true) }
        provedor.sessao.value = SessaoNuvem.Conectado("u1", "p@example.com")
        vinculos.salvar(VinculoNuvem("content://x", "a", "", "", "", 1, 1))
        return prefs.deviceId()
    }

    @Test
    fun `apaga banco, preferencias e sessao local sem chamar a nuvem`() =
        runTest {
            val deviceId = comDados()
            provedor.semRede = true // funciona offline

            apagar.apagar()

            assertTrue(db.contaDao().observarAtivas().first().isEmpty())
            assertEquals(0L, db.syncDao().cursor("contas"))
            val p = prefs.preferencias.first()
            assertFalse(p.primeiraAberturaConcluida)
            assertFalse(p.ocultarValores || p.bloqueioAtivo)
            assertEquals(Tema.SISTEMA, p.tema)
            assertEquals(deviceId, prefs.deviceId(), "device_id é mantido")
            assertEquals(SessaoNuvem.Desconectado, provedor.sessao.value)
            assertEquals(1, provedor.sessoesLocaisEncerradas)
            assertEquals(null, vinculos.obter(), "sincronização por arquivo desligada")
            assertEquals(0, provedor.saidas + provedor.exclusoes, "nenhuma chamada à nuvem")
        }

    @Test
    fun `excluir conta so apaga os dados locais depois da resposta 200`() =
        runTest {
            comDados()
            val excluir = ExcluirContaRepository(provedor, apagar)

            provedor.semRede = true
            assertEquals(ResultadoExclusao.SEM_REDE, excluir.excluir())
            provedor.semRede = false
            provedor.falhaExclusao = FalhaRemotaException("EXCLUIR_500")
            assertEquals(ResultadoExclusao.FALHA, excluir.excluir())
            provedor.falhaExclusao = SessaoExpiradaException()
            assertEquals(ResultadoExclusao.SESSAO_EXPIRADA, excluir.excluir())
            assertTrue(db.contaDao().observarAtivas().first().isNotEmpty(), "nada apagado sem o 200")

            provedor.falhaExclusao = null
            assertEquals(ResultadoExclusao.EXCLUIDA, excluir.excluir())
            assertEquals(1, provedor.exclusoes)
            assertTrue(db.contaDao().observarAtivas().first().isEmpty())
            assertFalse(prefs.preferencias.first().primeiraAberturaConcluida)
        }
}
