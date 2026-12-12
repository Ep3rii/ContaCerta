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
    fun `intervalo - o primeiro toque marca o De, o seguinte o Ate (spec 020)`() {
        val d = { dia: Int -> LocalDate(2026, 3, dia) }
        var s = SelecaoDeDatas(null, null, intervalo = true)
        assertNull(s.datas(), "sem nenhuma data, nada para aplicar")
        s = s.tocar(d(10))
        assertEquals(d(10), s.inicio)
        assertTrue(s.editandoFim, "depois do De, o destaque passa para o Até")
        assertNull(s.datas(), "só com o De ainda não dá para aplicar")
        s = s.tocar(d(20))
        assertEquals(d(10)..d(20), s.datas())
        assertTrue(s.noMeio(d(15)))
        assertFalse(s.noMeio(d(10)))
        assertTrue(s.marcado(d(20)))
        s = s.tocar(d(25))
        assertEquals(d(10)..d(25), s.datas(), "com o Até em destaque, outro toque corrige o fim")
        s = s.tocar(d(5))
        assertEquals(d(5)..d(25), s.datas(), "um dia antes do De passa a ser o novo começo")
        assertEquals(d(12)..d(12), SelecaoDeDatas(null, null, true).tocar(d(12)).tocar(d(12)).datas(), "um dia só")
    }

    @Test
    fun `intervalo - tocar no De corrige so o comeco`() {
        val d = { dia: Int -> LocalDate(2026, 3, dia) }
        val s = SelecaoDeDatas(d(10), d(20), intervalo = true, editandoFim = true).editarInicio()
        assertFalse(s.editandoFim)
        assertEquals(d(12)..d(20), s.tocar(d(12)).datas())
        assertTrue(s.tocar(d(12)).editandoFim)
        val depois = s.tocar(d(25))
        assertEquals(d(25), depois.inicio)
        assertNull(depois.fim, "um começo depois do fim apaga o fim")
    }

    @Test
    fun `atalhos de datas`() {
        val hoje = LocalDate(2026, 12, 12)
        assertEquals(LocalDate(2026, 12, 6)..hoje, AtalhoDeDatas.ULTIMOS_7_DIAS.intervalo(hoje))
        assertEquals(LocalDate(2026, 11, 13)..hoje, AtalhoDeDatas.ULTIMOS_30_DIAS.intervalo(hoje))
        assertEquals(LocalDate(2026, 11, 1)..LocalDate(2026, 11, 30), AtalhoDeDatas.MES_PASSADO.intervalo(hoje))
        assertEquals(LocalDate(2026, 9, 13)..hoje, AtalhoDeDatas.ULTIMOS_3_MESES.intervalo(hoje))
        assertEquals(LocalDate(2026, 1, 1)..hoje, AtalhoDeDatas.ESTE_ANO.intervalo(hoje))
        assertEquals(LocalDate(2025, 12, 1)..LocalDate(2025, 12, 31), AtalhoDeDatas.MES_PASSADO.intervalo(LocalDate(2026, 1, 5)))
    }

    @Test
    fun `data unica - cada toque troca a data`() {
        val s = SelecaoDeDatas(LocalDate(2026, 3, 1), LocalDate(2026, 3, 1), intervalo = false).tocar(LocalDate(2026, 3, 9))
        assertEquals(LocalDate(2026, 3, 9)..LocalDate(2026, 3, 9), s.datas())
        assertNull(SelecaoDeDatas(null, null, false).datas())
    }
}
