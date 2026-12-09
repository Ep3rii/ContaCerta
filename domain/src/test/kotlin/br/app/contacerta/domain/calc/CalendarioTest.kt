package br.app.contacerta.domain.calc

import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CalendarioTest {
    @Test
    fun `grade comeca no domingo e tem sempre 6 semanas`() {
        val marco = GradeDoMes.semanas(YearMonth(2026, 3))
        assertEquals(6, marco.size)
        assertEquals(LocalDate(2026, 3, 1), marco[0][0])
        assertEquals(LocalDate(2026, 3, 31), marco[4][2])
        assertNull(marco[5][0])
        val dezembro = GradeDoMes.semanas(YearMonth(2026, 12))
        assertEquals(listOf(null, null), dezembro[0].take(2))
        assertEquals(LocalDate(2026, 12, 1), dezembro[0][2])
        assertEquals(31, GradeDoMes.semanas(YearMonth(2026, 12)).flatten().count { it != null })
    }

    @Test
    fun `intervalo - primeiro toque e o inicio, segundo e o fim, antes do inicio recomeca`() {
        val d = { dia: Int -> LocalDate(2026, 3, dia) }
        var s = SelecaoDeDatas(null, null, intervalo = true)
        s = s.tocar(d(10))
        assertEquals(d(10)..d(10), s.datas())
        s = s.tocar(d(20))
        assertEquals(d(10)..d(20), s.datas())
        assertTrue(s.noMeio(d(15)))
        assertFalse(s.noMeio(d(10)))
        assertTrue(s.marcado(d(20)))
        assertEquals(SelecaoDeDatas(d(5), null, true), s.tocar(d(5)))
        assertEquals(SelecaoDeDatas(d(5), null, true), SelecaoDeDatas(d(10), null, true).tocar(d(5)))
    }

    @Test
    fun `data unica - cada toque troca a data`() {
        val s = SelecaoDeDatas(LocalDate(2026, 3, 1), LocalDate(2026, 3, 1), intervalo = false).tocar(LocalDate(2026, 3, 9))
        assertEquals(LocalDate(2026, 3, 9)..LocalDate(2026, 3, 9), s.datas())
        assertNull(SelecaoDeDatas(null, null, false).datas())
    }
}
