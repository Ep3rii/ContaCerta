package br.app.contacerta.domain.importacao

import br.app.contacerta.domain.model.Money
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class DedupeKeyTest {
    private val data = LocalDate(2026, 3, 10)

    private fun chave(
        data: LocalDate = this.data,
        conta: String = "Nubank",
        descricao: String = "Supermercado",
        entrada: Long = 0,
        saida: Long = 48_730,
        te: Long = 0,
        ts: Long = 0,
    ) = DedupeKey.gerar(data, conta, descricao, Money(entrada), Money(saida), Money(te), Money(ts))

    @Test
    fun `mesmos dados geram a mesma chave, ignorando acentos, maiusculas e espacos`() {
        assertEquals(chave(), chave(conta = " NUBANK ", descricao = "SUPERMERCADO"))
        assertEquals(chave(descricao = "Café"), chave(descricao = "cafe"))
    }

    @Test
    fun `qualquer campo diferente muda a chave`() {
        val base = chave()
        assertNotEquals(base, chave(data = LocalDate(2026, 3, 11)))
        assertNotEquals(base, chave(conta = "Inter"))
        assertNotEquals(base, chave(descricao = "Supermercado X"))
        assertNotEquals(base, chave(entrada = 1))
        assertNotEquals(base, chave(saida = 48_731))
        assertNotEquals(base, chave(te = 1))
        assertNotEquals(base, chave(ts = 1))
    }

    @Test
    fun `chave tem tamanho fixo`() {
        assertEquals(64, chave(descricao = "x".repeat(140)).length)
    }
}
