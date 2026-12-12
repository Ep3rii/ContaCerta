package br.app.contacerta.domain.calc

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PeriodoTest {
    private val anos = listOf(2028, 2026, 2025)

    @Test
    fun `combinacoes validas e invalidas (P1)`() {
        Periodo(3, 2026)
        Periodo(0, 2026)
        Periodo.TODOS
        assertFailsWith<IllegalArgumentException> { Periodo(3, 0) }
        assertFailsWith<IllegalArgumentException> { Periodo(13, 2026) }
    }

    @Test
    fun `contem respeita mes, ano e todos`() {
        val d = LocalDate(2026, 3, 31)
        assertTrue(Periodo(3, 2026).contem(d))
        assertFalse(Periodo(4, 2026).contem(d))
        assertTrue(Periodo(0, 2026).contem(d))
        assertFalse(Periodo(0, 2025).contem(d))
        assertTrue(Periodo.TODOS.contem(d))
    }

    @Test
    fun `intervalo de datas do periodo inclui ano bissexto e virada de ano`() {
        assertEquals(LocalDate(2028, 2, 1)..LocalDate(2028, 2, 29), Periodo(2, 2028).intervalo())
        assertEquals(LocalDate(2026, 12, 1)..LocalDate(2026, 12, 31), Periodo(12, 2026).intervalo())
        assertEquals(LocalDate(2026, 1, 1)..LocalDate(2026, 12, 31), Periodo(0, 2026).intervalo())
        assertEquals(null, Periodo.TODOS.intervalo())
    }

    @Test
    fun `escolher mes com ano Todos seleciona o ano mais recente com dados`() {
        assertEquals(Periodo(3, 2028), SeletorPeriodo.escolherMes(Periodo.TODOS, 3, anos, anoAtual = 2026))
        assertEquals(Periodo(3, 2026), SeletorPeriodo.escolherMes(Periodo.TODOS, 3, emptyList(), anoAtual = 2026))
        assertEquals(Periodo(5, 2025), SeletorPeriodo.escolherMes(Periodo(1, 2025), 5, anos, anoAtual = 2026))
        assertEquals(Periodo(0, 2025), SeletorPeriodo.escolherMes(Periodo(1, 2025), 0, anos, anoAtual = 2026))
    }

    @Test
    fun `ano Todos zera o mes`() {
        assertEquals(Periodo.TODOS, SeletorPeriodo.escolherAno(Periodo(3, 2026), 0))
        assertEquals(Periodo(3, 2025), SeletorPeriodo.escolherAno(Periodo(3, 2026), 2025))
    }

    @Test
    fun `periodo salvo invalido e saneado`() {
        assertEquals(Periodo(3, 2028), SeletorPeriodo.sanear(3, 0, anos, 2026))
        assertEquals(Periodo.TODOS, SeletorPeriodo.sanear(0, 0, anos, 2026))
        assertEquals(Periodo(0, 2026), SeletorPeriodo.sanear(99, 2026, anos, 2026))
    }

    @Test
    fun `anos disponiveis do mais recente para o mais antigo`() {
        val datas = listOf(LocalDate(2025, 1, 1), LocalDate(2028, 2, 29), LocalDate(2026, 3, 1), LocalDate(2026, 4, 1))
        assertEquals(listOf(2028, 2026, 2025), SeletorPeriodo.anosDisponiveis(datas))
    }

    @Test
    fun `rotulos iguais aos do prototipo`() {
        assertEquals("Março de 2026", Periodo(3, 2026).rotulo())
        assertEquals("Todos os meses de 2026", Periodo(0, 2026).rotulo())
        assertEquals("Todo o período", Periodo.TODOS.rotulo())
        assertEquals(12, Periodo.MESES.size)
    }

    @Test
    fun `trocar de modo mantem o ano e completa com hoje (spec 003)`() {
        val hoje = LocalDate(2026, 12, 8)
        assertEquals(Periodo(12, 2026), SeletorPeriodo.comModo(Periodo.TODOS, ModoPeriodo.MES, hoje))
        assertEquals(Periodo(12, 2024), SeletorPeriodo.comModo(Periodo(0, 2024), ModoPeriodo.MES, hoje))
        assertEquals(Periodo(0, 2024), SeletorPeriodo.comModo(Periodo(3, 2024), ModoPeriodo.ANO, hoje))
        assertEquals(Periodo(3, 2024), SeletorPeriodo.comModo(Periodo(3, 2024), ModoPeriodo.MES, hoje))
        assertEquals(Periodo.TODOS, SeletorPeriodo.comModo(Periodo(3, 2024), ModoPeriodo.TUDO, hoje))
    }

    @Test
    fun `mover vira o ano e nao sai dos limites (spec 003)`() {
        assertEquals(Periodo(1, 2027), SeletorPeriodo.mover(Periodo(12, 2026), 1))
        assertEquals(Periodo(12, 2025), SeletorPeriodo.mover(Periodo(1, 2026), -1))
        assertEquals(Periodo(0, 2025), SeletorPeriodo.mover(Periodo(0, 2026), -1))
        assertEquals(Periodo.TODOS, SeletorPeriodo.mover(Periodo.TODOS, 1))
        assertEquals(Periodo(1, 1900), SeletorPeriodo.mover(Periodo(1, 1900), -1))
        assertEquals(Periodo(0, 2200), SeletorPeriodo.mover(Periodo(0, 2200), 1))
    }

    @Test
    fun `semana vai de domingo a sabado (spec 003)`() {
        val domingo = LocalDate(2026, 12, 6)
        val semana = Periodo.semana(LocalDate(2026, 12, 8))
        assertEquals(domingo, semana.inicio)
        assertEquals(semana, Periodo.semana(domingo))
        assertEquals(semana, Periodo.semana(LocalDate(2026, 12, 12)))
        assertEquals(ModoPeriodo.SEMANA, semana.modo)
        assertTrue(semana.contem(domingo) && semana.contem(LocalDate(2026, 12, 12)))
        assertFalse(semana.contem(LocalDate(2026, 12, 5)) || semana.contem(LocalDate(2026, 12, 13)))
        assertEquals("6 a 12 de dezembro de 2026", semana.rotulo())
        assertEquals("27/12/2026 a 02/01/2027", Periodo.semana(LocalDate(2026, 12, 31)).rotulo())
        assertFailsWith<IllegalArgumentException> { Periodo(3, 2026, domingo) }
    }

    @Test
    fun `semana - trocar de modo, mover e recuperar das preferencias (spec 003)`() {
        val hoje = LocalDate(2026, 12, 8)
        val atual = Periodo.semana(hoje)
        val virada = Periodo.semana(LocalDate(2027, 1, 1))
        assertEquals(atual, SeletorPeriodo.comModo(Periodo.TODOS, ModoPeriodo.SEMANA, hoje))
        assertEquals(atual, SeletorPeriodo.comModo(Periodo(12, 2026), ModoPeriodo.SEMANA, hoje))
        assertEquals(Periodo.semana(LocalDate(2026, 3, 1)), SeletorPeriodo.comModo(Periodo(3, 2026), ModoPeriodo.SEMANA, hoje))
        assertEquals(Periodo(12, 2026), SeletorPeriodo.comModo(virada, ModoPeriodo.MES, hoje))
        assertEquals(Periodo(3, 2026), SeletorPeriodo.comModo(Periodo.semana(LocalDate(2026, 3, 10)), ModoPeriodo.MES, hoje))
        assertEquals(Periodo(0, 2026), SeletorPeriodo.comModo(atual, ModoPeriodo.ANO, hoje))
        assertEquals(Periodo.semana(LocalDate(2026, 12, 15)), SeletorPeriodo.mover(atual, 1))
        assertEquals(atual, SeletorPeriodo.mover(virada, -3).let { SeletorPeriodo.comModo(it, ModoPeriodo.SEMANA, hoje) })
        assertEquals(atual, SeletorPeriodo.sanear(0, 2026, emptyList(), 2026, LocalDate(2026, 12, 6)))
        assertEquals(Periodo(0, 2026), SeletorPeriodo.escolherMes(atual, 0, emptyList(), 2026))
        assertEquals(Periodo(0, 2025), SeletorPeriodo.escolherAno(atual, 2025))
    }

    @Test
    fun `datas escolhidas incluem as duas pontas (spec 003)`() {
        val p = Periodo.entre(LocalDate(2026, 11, 20), LocalDate(2026, 12, 5))
        assertEquals(ModoPeriodo.PERSONALIZADO, p.modo)
        assertTrue(p.contem(LocalDate(2026, 11, 20)) && p.contem(LocalDate(2026, 12, 5)))
        assertFalse(p.contem(LocalDate(2026, 11, 19)) || p.contem(LocalDate(2026, 12, 6)))
        assertEquals("20/11/2026 a 05/12/2026", p.rotulo())
        assertEquals("8 de dezembro de 2026", Periodo.entre(LocalDate(2026, 12, 8), LocalDate(2026, 12, 8)).rotulo())
        assertFailsWith<IllegalArgumentException> { Periodo.entre(LocalDate(2026, 12, 8), LocalDate(2026, 12, 7)) }
        assertFailsWith<IllegalArgumentException> { Periodo(0, 2026, fim = LocalDate(2026, 12, 7)) }
    }

    @Test
    fun `datas escolhidas - mover anda a duracao, trocar de modo e recuperar (spec 003)`() {
        val hoje = LocalDate(2026, 12, 8)
        val primeiro = LocalDate(2026, 3, 1)
        val p = Periodo.entre(primeiro, LocalDate(2026, 3, 10))
        assertEquals(Periodo.entre(LocalDate(2026, 3, 11), LocalDate(2026, 3, 20)), SeletorPeriodo.mover(p, 1))
        assertEquals(Periodo.entre(LocalDate(2026, 2, 19), LocalDate(2026, 2, 28)), SeletorPeriodo.mover(p, -1))
        assertEquals(Periodo(3, 2026), SeletorPeriodo.comModo(p, ModoPeriodo.MES, hoje))
        assertEquals(Periodo.semana(primeiro), SeletorPeriodo.comModo(p, ModoPeriodo.SEMANA, hoje))
        val mesAtual = Periodo.entre(LocalDate(2026, 12, 1), LocalDate(2026, 12, 31))
        assertEquals(mesAtual, SeletorPeriodo.comModo(Periodo.TODOS, ModoPeriodo.PERSONALIZADO, hoje))
        assertEquals(mesAtual, SeletorPeriodo.comModo(Periodo(12, 2026), ModoPeriodo.PERSONALIZADO, hoje))
        assertEquals(p, SeletorPeriodo.sanear(0, 2026, emptyList(), 2026, p.inicio, p.fim))
        assertEquals(Periodo.semana(primeiro), SeletorPeriodo.sanear(0, 2026, emptyList(), 2026, primeiro, LocalDate(2026, 2, 1)))
    }

    @Test
    fun `o Inicio mostra o mes do periodo global ou, fora do modo mes, o mes de hoje (spec 019)`() {
        val hoje = LocalDate(2026, 12, 12)
        assertEquals(Periodo(3, 2026), SeletorPeriodo.mesDoInicio(Periodo(3, 2026), hoje))
        assertEquals(Periodo(12, 2026), SeletorPeriodo.mesDoInicio(Periodo.TODOS, hoje))
        assertEquals(Periodo(12, 2026), SeletorPeriodo.mesDoInicio(Periodo(0, 2025), hoje))
        assertEquals(Periodo(12, 2026), SeletorPeriodo.mesDoInicio(Periodo.semana(LocalDate(2026, 3, 4)), hoje))
    }
}
