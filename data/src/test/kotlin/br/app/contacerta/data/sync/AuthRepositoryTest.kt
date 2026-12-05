package br.app.contacerta.data.sync

import androidx.test.core.app.ApplicationProvider
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.DatabaseFactory
import br.app.contacerta.data.db.entity.SyncCursorEntity
import br.app.contacerta.data.repo.CadastroRepositoryImpl
import br.app.contacerta.data.testutil.MetadadosFake
import br.app.contacerta.domain.model.Preferencias
import br.app.contacerta.domain.repo.PreferenciasRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.security.MessageDigest
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** T135 — login por código, Google com nonce, erros que não bloqueiam o uso local e saída (US7-6). */
@RunWith(RobolectricTestRunner::class)
class AuthRepositoryTest {
    private lateinit var db: ContaCertaDatabase
    private val provedor = ProvedorAuthFalso()
    private var agora = 1_000_000L
    private val prefs =
        object : PreferenciasRepository {
            override val preferencias = MutableStateFlow(Preferencias(primeiraAberturaConcluida = true))

            override suspend fun atualizar(transformacao: (Preferencias) -> Preferencias) {
                preferencias.value = transformacao(preferencias.value)
            }
        }
    private lateinit var auth: AuthRepository

    @Before
    fun setUp() {
        db = DatabaseFactory.emMemoria(ApplicationProvider.getApplicationContext())
        auth = AuthRepository(provedor, db, prefs, googleDisponivel = true) { agora }
    }

    @After
    fun tearDown() = db.close()

    private suspend fun comDadosLocais() {
        CadastroRepositoryImpl(db, MetadadosFake(1, "a")).carregarListaSugerida()
        db.syncDao().marcarTudoParaEnvio()
        // Simula que tudo já subiu numa conta anterior.
        db.openHelper.writableDatabase.execSQL("UPDATE grupos SET dirty = 0")
        db.openHelper.writableDatabase.execSQL("UPDATE contas SET dirty = 0")
        db.openHelper.writableDatabase.execSQL("UPDATE categorias SET dirty = 0")
        db.openHelper.writableDatabase.execSQL("UPDATE subcategorias SET dirty = 0")
        db.openHelper.writableDatabase.execSQL("UPDATE config_usuario SET dirty = 0")
        db.syncDao().gravarCursor(SyncCursorEntity("contas", 42))
    }

    @Test
    fun `codigo de 6 digitos entra e marca tudo para envio`() =
        runTest {
            comDadosLocais()
            assertEquals(0, db.syncDao().observarPendentes().first())

            assertEquals(ResultadoAuth.Ok, auth.enviarCodigo("  pessoa@example.com "))
            assertEquals(listOf("pessoa@example.com"), provedor.enviados)
            assertEquals(ResultadoAuth.Ok, auth.verificarCodigo("pessoa@example.com", "123456"))

            assertIs<SessaoNuvem.Conectado>(auth.sessao.first())
            assertTrue(db.syncDao().observarPendentes().first() > 0, "primeiro login envia os dados locais")
            assertEquals(0L, db.syncDao().cursor("contas"), "cursores zerados: pull completo")
        }

    @Test
    fun `email e codigo mal formados nao chamam o servidor`() =
        runTest {
            assertEquals(ResultadoAuth.Erro(ErroAuth.EMAIL_INVALIDO), auth.enviarCodigo("sem-arroba"))
            assertEquals(ResultadoAuth.Erro(ErroAuth.CODIGO_FORMATO), auth.verificarCodigo("p@example.com", "12a456"))
            assertEquals(ResultadoAuth.Erro(ErroAuth.CODIGO_FORMATO), auth.verificarCodigo("p@example.com", "12345"))
            assertTrue(provedor.enviados.isEmpty())
        }

    @Test
    fun `codigo errado ou expirado mostra erro e continua desconectado`() =
        runTest {
            auth.enviarCodigo("p@example.com")
            assertEquals(ResultadoAuth.Erro(ErroAuth.CODIGO_INVALIDO), auth.verificarCodigo("p@example.com", "000000"))
            provedor.codigoExpirado = true
            assertEquals(ResultadoAuth.Erro(ErroAuth.CODIGO_INVALIDO), auth.verificarCodigo("p@example.com", "123456"))
            assertEquals(SessaoNuvem.Desconectado, auth.sessao.first())
        }

    @Test
    fun `reenvio so depois de 60 segundos`() =
        runTest {
            auth.enviarCodigo("p@example.com")
            agora += 10_000
            assertEquals(50, auth.segundosParaReenviar())
            assertEquals(ResultadoAuth.Erro(ErroAuth.AGUARDE_REENVIO), auth.enviarCodigo("p@example.com"))
            agora += 50_000
            assertEquals(0, auth.segundosParaReenviar())
            assertEquals(ResultadoAuth.Ok, auth.enviarCodigo("p@example.com"))
            assertEquals(2, provedor.enviados.size)
        }

    @Test
    fun `sem rede e limite de envios viram mensagens`() =
        runTest {
            provedor.semRede = true
            assertEquals(ResultadoAuth.Erro(ErroAuth.SEM_REDE), auth.enviarCodigo("p@example.com"))
            assertEquals(0, auth.segundosParaReenviar(), "falha não inicia a espera")
            provedor.semRede = false
            provedor.limite = true
            assertEquals(ResultadoAuth.Erro(ErroAuth.LIMITE_ENVIOS), auth.enviarCodigo("p@example.com"))
        }

    @Test
    fun `google envia o nonce bruto e o hash vai ao Google`() =
        runTest {
            val nonce = auth.novoNonce()
            val hash = MessageDigest.getInstance("SHA-256").digest(nonce.bruto.toByteArray()).joinToString("") { "%02x".format(it) }
            assertEquals(hash, nonce.hash)
            assertEquals(ResultadoAuth.Ok, auth.entrarComGoogle("id-token", nonce))
            assertEquals("id-token" to nonce.bruto, provedor.googleRecebido)
        }

    @Test
    fun `google desativado e build sem nuvem`() =
        runTest {
            val semGoogle = AuthRepository(provedor, db, prefs, googleDisponivel = false)
            assertEquals(ResultadoAuth.Erro(ErroAuth.INDISPONIVEL), semGoogle.entrarComGoogle("t", semGoogle.novoNonce()))
            val semNuvem = AuthRepository(ProvedorAuthFalso(disponivel = false), db, prefs, googleDisponivel = true)
            assertFalse(semNuvem.nuvemDisponivel)
            assertEquals(ResultadoAuth.Erro(ErroAuth.INDISPONIVEL), semNuvem.enviarCodigo("p@example.com"))
        }

    @Test
    fun `sair mantendo dados apaga so sessao e cursores`() =
        runTest {
            comDadosLocais()
            auth.enviarCodigo("p@example.com")
            auth.verificarCodigo("p@example.com", "123456")
            db.syncDao().gravarCursor(SyncCursorEntity("contas", 7))

            auth.sair(apagarDados = false)

            assertEquals(SessaoNuvem.Desconectado, auth.sessao.first())
            assertEquals(0L, db.syncDao().cursor("contas"))
            assertTrue(db.contaDao().observarAtivas().first().isNotEmpty())
            assertTrue(prefs.preferencias.value.primeiraAberturaConcluida)
        }

    @Test
    fun `sair apagando dados esvazia o banco e volta a primeira abertura`() =
        runTest {
            comDadosLocais()
            auth.sair(apagarDados = true)
            assertEquals(1, provedor.saidas)
            assertTrue(db.contaDao().observarAtivas().first().isEmpty())
            assertFalse(prefs.preferencias.value.primeiraAberturaConcluida)
        }
}
