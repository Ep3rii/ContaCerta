package br.app.contacerta.data.security

import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.app.contacerta.data.db.DatabaseFactory
import br.app.contacerta.data.db.entity.GrupoEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFails

/** T017 — o banco SQLCipher não abre sem a chave e a chave sobrevive a reinícios (FR-032). */
@RunWith(AndroidJUnit4::class)
class BancoCriptografadoTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Before
    @After
    fun limpar() {
        context.deleteDatabase(DatabaseFactory.NOME_ARQUIVO)
    }

    @Test
    fun chaveEhEstavelEntreInstancias() {
        val k1 = CofreDaChaveDoBanco(context, alias = "teste_db", nomeArquivo = "teste.key").chaveDoBanco()
        val k2 = CofreDaChaveDoBanco(context, alias = "teste_db", nomeArquivo = "teste.key").chaveDoBanco()
        assertEquals(32, k1.size)
        assertContentEquals(k1, k2)
    }

    @Test
    fun bancoNaoAbreSemChave() =
        runTest {
            val chave = CofreDaChaveDoBanco(context, alias = "teste_db", nomeArquivo = "teste.key").chaveDoBanco()
            val db = DatabaseFactory.criptografado(context, chave)
            db.grupoDao().upsert(
                GrupoEntity("g1", "Necessidades", "necessidades", "NECESSIDADES", false, 0, 1, 1, null, "d"),
            )
            assertEquals(1, db.grupoDao().observarAtivos().first().size)
            db.close()

            val caminho = context.getDatabasePath(DatabaseFactory.NOME_ARQUIVO).path
            assertFails {
                SQLiteDatabase.openDatabase(caminho, null, SQLiteDatabase.OPEN_READONLY).use {
                    it.rawQuery("SELECT count(*) FROM grupos", null).use { c -> c.moveToFirst() }
                }
            }

            val reaberto = DatabaseFactory.criptografado(context, chave)
            assertEquals(1, reaberto.grupoDao().observarAtivos().first().size)
            reaberto.close()
        }
}
