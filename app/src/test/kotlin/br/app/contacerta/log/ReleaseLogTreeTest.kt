package br.app.contacerta.log

import android.util.Log
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A versão publicada registra o código do evento, e nunca textos livres (FR-036). */
class ReleaseLogTreeTest {
    private val linhas = mutableListOf<String>()
    private val arvore = ReleaseLogTree { _, _, texto -> linhas += texto }

    @Test
    fun `mantem o evento e descarta os campos`() {
        arvore.w(IllegalStateException("Aluguel R$ 1.500"), "evento=contas_nao_carregadas nome=Aluguel")
        assertEquals(listOf("evento=contas_nao_carregadas excecao=IllegalStateException"), linhas)
    }

    @Test
    fun `mensagem de biblioteca vira evento sem nome`() {
        arvore.w("Conta Nubank com saldo 10")
        assertEquals(listOf("evento=sem_nome excecao=nenhuma"), linhas)
    }

    @Test
    fun `informacao nao e registrada`() {
        arvore.log(Log.INFO, "evento=cadastro_mesclado")
        assertTrue(linhas.isEmpty())
    }
}
