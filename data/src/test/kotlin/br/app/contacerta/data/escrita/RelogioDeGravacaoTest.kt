package br.app.contacerta.data.escrita

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.RelogioDoBanco
import br.app.contacerta.data.repo.CadastroRepositoryImpl
import br.app.contacerta.data.testutil.MetadadosFake
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** O relógio das gravações nunca volta atrás, nem depois de reabrir o app. */
@RunWith(RobolectricTestRunner::class)
class RelogioDeGravacaoTest {
    @Test
    fun `nunca repete e acompanha o aparelho mais adiantado`() {
        val relogio = RelogioDeGravacao { 100 }
        assertEquals(listOf(100L, 101L), listOf(relogio.agora(), relogio.agora()))
        relogio.avancarPara(500)
        relogio.avancarPara(50)
        assertEquals(501, relogio.agora())
    }

    @Test
    fun `ao abrir o banco, parte da ultima alteracao gravada`() =
        runTest {
            fun abrir(relogio: RelogioDeGravacao): ContaCertaDatabase =
                Room
                    .databaseBuilder(ApplicationProvider.getApplicationContext(), ContaCertaDatabase::class.java, "relogio.db")
                    .allowMainThreadQueries()
                    .addCallback(RelogioDoBanco(relogio))
                    .build()
            abrir(RelogioDeGravacao()).run {
                CadastroRepositoryImpl(this, MetadadosFake(90_000, "a")).carregarListaSugerida()
                close()
            }
            val relogio = RelogioDeGravacao { 100 }
            abrir(relogio).run {
                recuperacaoDao().idsAtivos()
                close()
            }
            assertTrue(relogio.agora() > 90_000)
        }
}
