package br.app.contacerta.data.repo

import androidx.test.core.app.ApplicationProvider
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.DatabaseFactory
import br.app.contacerta.data.testutil.MetadadosFake
import br.app.contacerta.domain.model.ConfigUsuario
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** T126 — metas 50/30/20: padrão, gravação sincronizável e validação da soma. */
@RunWith(RobolectricTestRunner::class)
class ConfigRepositoryTest {
    private lateinit var db: ContaCertaDatabase
    private lateinit var repo: ConfigRepositoryImpl

    @Before
    fun setUp() {
        db = DatabaseFactory.emMemoria(ApplicationProvider.getApplicationContext())
        repo = ConfigRepositoryImpl(db, MetadadosFake())
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `sem configuracao gravada valem 50, 30 e 20`() =
        runTest {
            assertEquals(ConfigUsuario(50, 30, 20), repo.observar().first())
        }

    @Test
    fun `grava metas que somam 100 e marca para sincronizar`() =
        runTest {
            repo.salvar(ConfigUsuario(60, 20, 20))
            assertEquals(ConfigUsuario(60, 20, 20), repo.observar().first())
            val e = db.configUsuarioDao().obter()!!
            assertTrue(e.dirty)
            repo.salvar(ConfigUsuario(50, 25, 25))
            assertEquals(e.createdAt, db.configUsuarioDao().obter()!!.createdAt)
        }

    @Test
    fun `recusa metas que nao somam 100`() =
        runTest {
            assertFailsWith<IllegalArgumentException> { repo.salvar(ConfigUsuario(60, 30, 20)) }
            assertEquals(ConfigUsuario(), repo.observar().first())
        }
}
