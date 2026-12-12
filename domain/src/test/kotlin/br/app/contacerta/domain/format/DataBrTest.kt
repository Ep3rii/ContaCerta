package br.app.contacerta.domain.format

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DataBrTest {
    @Test
    fun `formata dd-mm-aaaa com barras`() {
        assertEquals("10/03/2026", DataBr.formatar(LocalDate(2026, 3, 10)))
        assertEquals("29/02/2028", DataBr.formatar(LocalDate(2028, 2, 29)))
    }

    @Test
    fun `interpreta os formatos da planilha`() {
        assertEquals(LocalDate(2026, 3, 10), DataBr.interpretar("10/03/2026"))
        assertEquals(LocalDate(2026, 3, 10), DataBr.interpretar("10-03-26"))
        assertEquals(LocalDate(2026, 3, 10), DataBr.interpretar("2026-03-10"))
        assertEquals(LocalDate(2026, 3, 1), DataBr.interpretar("1/3/2026"))
        assertEquals(LocalDate(1999, 12, 31), DataBr.interpretar("31-12-99"))
        assertEquals(LocalDate(2069, 1, 1), DataBr.interpretar("01/01/69"))
        assertEquals(LocalDate(1970, 1, 1), DataBr.interpretar("01/01/70"))
    }

    @Test
    fun `datas invalidas resultam em null`() {
        assertNull(DataBr.interpretar("31/02/2026"))
        assertNull(DataBr.interpretar("29/02/2027"))
        assertNull(DataBr.interpretar("2026/13/01"))
        assertNull(DataBr.interpretar(""))
        assertNull(DataBr.interpretar("ontem"))
    }

    @Test
    fun `ano bissexto e virada de ano`() {
        assertEquals(LocalDate(2028, 2, 29), DataBr.interpretar("29/02/2028"))
        assertEquals(LocalDate(2027, 1, 1), DataBr.interpretar("01/01/2027"))
    }

    @Test
    fun `serial do Excel no sistema 1900 com o bug de 29-02-1900`() {
        assertEquals(LocalDate(1900, 1, 1), DataBr.deSerialExcel(1.0))
        assertEquals(LocalDate(1900, 2, 28), DataBr.deSerialExcel(59.0))
        assertNull(DataBr.deSerialExcel(60.0))
        assertEquals(LocalDate(1900, 3, 1), DataBr.deSerialExcel(61.0))
        assertEquals(LocalDate(2026, 3, 10), DataBr.deSerialExcel(46091.0))
        assertEquals(LocalDate(2026, 3, 10), DataBr.deSerialExcel(46091.75))
        assertNull(DataBr.deSerialExcel(0.0))
    }

    @Test
    fun `data por extenso para o topo do Inicio`() {
        assertEquals("Sexta-feira, 11 de dezembro", DataBr.porExtenso(LocalDate(2026, 12, 11)))
        assertEquals("Domingo, 1 de março", DataBr.porExtenso(LocalDate(2026, 3, 1)))
    }
}
