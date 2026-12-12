package br.app.contacerta.domain.importacao

import br.app.contacerta.domain.model.Money
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Prévia das primeiras linhas no ajuste das colunas (spec 017, E7). */
class PreviaDaImportacaoTest {
    private val aba =
        AbaInspecionada(
            nome = "extrato",
            linhas =
                listOf(
                    listOf("Quando", "O quê", "Quanto"),
                    listOf("10/03/2026", "Padaria", "-12,50"),
                    listOf("", "", ""),
                    listOf("sem data", "Feira", "-30,00"),
                    listOf("11/03/2026", "Salário", "5000,00"),
                    listOf("12/03/2026", "Cinema", "-40,00"),
                ),
            sugerido = MapeamentoManual(0, mapOf(0 to CampoPlanilha.DATA, 1 to CampoPlanilha.DESCRICAO, 2 to CampoPlanilha.VALOR)),
            duvida = null,
        )

    @Test
    fun `tres primeiras linhas de dados, pulando as vazias e mostrando as com problema`() {
        val previa = PreviaDaImportacao.linhas(aba, aba.sugerido)
        assertEquals(3, previa.size)
        val padaria = assertIs<ResultadoLinha.Valida>(previa[0]).linha
        assertEquals(LocalDate(2026, 3, 10) to "Padaria", padaria.data to padaria.descricao)
        assertEquals(Money(1250), padaria.saida)
        assertEquals(ResultadoLinha.SemData, previa[1])
        assertEquals(Money(500000), assertIs<ResultadoLinha.Valida>(previa[2]).linha.entrada)
    }

    @Test
    fun `sem data nem valor escolhidos nao ha previa`() {
        assertTrue(PreviaDaImportacao.linhas(aba, MapeamentoManual(0, mapOf(1 to CampoPlanilha.DESCRICAO))).isEmpty())
    }
}
