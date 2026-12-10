package br.app.contacerta.ui.components

import br.app.contacerta.domain.model.Money
import br.app.contacerta.ui.lancamentos.ItemLancamento
import br.app.contacerta.ui.lancamentos.TipoItem
import kotlinx.datetime.LocalDate
import org.junit.Test
import kotlin.test.assertEquals

class SiglaTransacaoTest {
    private fun item(
        detalhe: String,
        parcela: String? = null,
    ) = ItemLancamento("1", LocalDate(2026, 3, 10), "x", detalhe, Money(100), TipoItem.SAIDA, false, parcela = parcela)

    @Test
    fun `sigla vem da categoria, sem a parcela`() {
        assertEquals("MO", sigla(item("Moradia • Nubank")))
        assertEquals("NC", sigla(item("Não Classificado • Nubank")))
        assertEquals("LB", sigla(item("Lazer e Bem-estar • Nubank")))
        assertEquals("LA", sigla(item("1/6 • Lazer • Cartão", parcela = "1/6")))
    }
}
