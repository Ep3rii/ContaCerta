package br.app.contacerta.domain.importacao

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DataFlexivelTest {
    private val dia = LocalDate(2026, 3, 10)

    private fun br(s: String) = DataFlexivel.interpretar(s, OrdemData.DIA_MES)

    private fun us(s: String) = DataFlexivel.interpretar(s, OrdemData.MES_DIA)

    @Test
    fun `numericas na ordem da planilha`() {
        assertEquals(dia, br("10/03/2026"))
        assertEquals(dia, br("10.03.26"))
        assertEquals(dia, us("03/10/2026"))
        assertEquals(dia, us("3-10-26"))
        assertEquals(dia, br("2026-03-10"))
        assertEquals(dia, us("2026-03-10T14:20:00"))
        assertEquals(dia, br("10/03/2026 14:20"))
        assertNull(br("31/02/2026"))
    }

    @Test
    fun `nomes de mes em portugues e ingles`() {
        assertEquals(dia, br("10/mar/2026"))
        assertEquals(dia, br("10-Mar-26"))
        assertEquals(dia, br("10 de março de 2026"))
        assertEquals(LocalDate(2026, 2, 5), br("5 fev 2026"))
        assertEquals(dia, us("Mar 10, 2026"))
        assertEquals(dia, us("March 10 2026"))
        assertEquals(LocalDate(2026, 12, 1), us("1 Dec 2026"))
        assertNull(br("10 xyz 2026"))
    }

    @Test
    fun `ordem decidida pelos dados e, na duvida, pelo idioma`() {
        assertEquals(OrdemData.DIA_MES, OrdemData.detectar(listOf("01/02/2026", "25/02/2026"), ingles = true))
        assertEquals(OrdemData.MES_DIA, OrdemData.detectar(listOf("02/01/2026", "02/25/2026"), ingles = false))
        assertEquals(OrdemData.MES_DIA, OrdemData.detectar(listOf("02/01/2026"), ingles = true))
        assertEquals(OrdemData.DIA_MES, OrdemData.detectar(listOf("02/01/2026"), ingles = false))
    }

    @Test
    fun `celulas de data, serial e texto que nao e data`() {
        assertEquals(dia, DataFlexivel.deCelula(Celula.Data(dia), OrdemData.DIA_MES))
        assertEquals(dia, DataFlexivel.deCelula(Celula.Numero(46091.0), OrdemData.DIA_MES))
        assertNull(DataFlexivel.deCelula(Celula.Texto("Mercado"), OrdemData.DIA_MES))
        assertNull(DataFlexivel.deCelula(Celula.Vazia, OrdemData.DIA_MES))
    }
}
