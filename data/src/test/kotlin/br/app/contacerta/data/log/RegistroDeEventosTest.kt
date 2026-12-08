package br.app.contacerta.data.log

import android.util.Log
import org.junit.After
import org.junit.Before
import org.junit.Test
import timber.log.Timber
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Formato dos logs estruturados (constituição, VIII.13). */
class RegistroDeEventosTest {
    private val linhas = mutableListOf<Pair<Int, String>>()
    private val arvore =
        object : Timber.Tree() {
            override fun log(
                priority: Int,
                tag: String?,
                message: String,
                t: Throwable?,
            ) {
                linhas += priority to message.lineSequence().first()
            }
        }

    @Before
    fun plantar() = Timber.plant(arvore)

    @After
    fun arrancar() = Timber.uproot(arvore)

    @Test
    fun `evento e campos saem como chave e valor`() {
        RegistroDeEventos.aviso("sincronizacao_falhou", null, "tabela" to "contas", "codigo" to "HTTP_500")
        RegistroDeEventos.informacao("cadastro_mesclado", IllegalStateException("x"), "tabela" to "grupos")
        assertEquals(Log.WARN to "evento=sincronizacao_falhou tabela=contas codigo=HTTP_500", linhas[0])
        assertEquals(Log.INFO to "evento=cadastro_mesclado tabela=grupos", linhas[1])
    }

    @Test
    fun `porcentagem no valor nao e interpretada como formato`() {
        RegistroDeEventos.aviso("metas_invalidas", null, "soma" to "90%s")
        assertEquals("evento=metas_invalidas soma=90%s", linhas.single().second)
    }

    @Test
    fun `nome de evento precisa ser um codigo, e nao uma frase`() {
        assertFailsWith<IllegalArgumentException> { RegistroDeEventos.aviso("Falha ao salvar Aluguel", null) }
    }
}
