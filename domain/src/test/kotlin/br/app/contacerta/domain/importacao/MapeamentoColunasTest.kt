package br.app.contacerta.domain.importacao

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** T085 — regra I1: abas válidas e mapeamento de colunas pelo nome normalizado. */
class MapeamentoColunasTest {
    private fun cab(vararg nomes: String) = nomes.map { if (it.isEmpty()) Celula.Vazia else Celula.Texto(it) }

    @Test
    fun `cabecalho completo da planilha financas pessoal`() {
        val m =
            assertNotNull(
                MapeamentoColunas.deCabecalho(
                    cab(
                        "Data",
                        "Conta",
                        "Descrição",
                        "Categoria",
                        "Subcategoria",
                        "Entrada",
                        "Saída",
                        "Transf. Entrada",
                        "Transf. Saída",
                        "Conta Vinculada",
                        "Grupo 50/30/20",
                    ),
                ),
            )
        assertEquals(CampoPlanilha.entries.toSet() - CampoPlanilha.VALOR - CampoPlanilha.TIPO, m.campos)
        assertEquals(0, m.indice(CampoPlanilha.DATA))
        assertEquals(2, m.indice(CampoPlanilha.DESCRICAO))
        assertEquals(7, m.indice(CampoPlanilha.TRANSF_ENTRADA))
        assertEquals(10, m.indice(CampoPlanilha.GRUPO))
    }

    @Test
    fun `nomes variam em acentos, maiusculas, pontuacao e espacos`() {
        val m = assertNotNull(MapeamentoColunas.deCabecalho(cab("  DATA ", "descricao", "Transferência  Saída", "GRUPO", "saida")))
        assertEquals(2, m.indice(CampoPlanilha.TRANSF_SAIDA))
        assertEquals(3, m.indice(CampoPlanilha.GRUPO))
        assertEquals(4, m.indice(CampoPlanilha.SAIDA))
        assertNull(m.indice(CampoPlanilha.CONTA))
    }

    @Test
    fun `colunas desconhecidas sao ignoradas e a primeira repetida vale`() {
        val m = assertNotNull(MapeamentoColunas.deCabecalho(cab("Observação", "Data", "Descrição", "", "Entrada", "Entrada")))
        assertEquals(setOf(CampoPlanilha.DATA, CampoPlanilha.DESCRICAO, CampoPlanilha.ENTRADA), m.campos)
        assertEquals(4, m.indice(CampoPlanilha.ENTRADA))
    }

    @Test
    fun `aba sem data ou sem descricao nem valor e invalida`() {
        assertNull(MapeamentoColunas.deCabecalho(cab("Data", "Conta", "Categoria")))
        // Sem data pelo nome: só o detector, olhando o conteúdo, pode achá-la.
        assertNull(MapeamentoColunas.deCabecalho(cab("Descrição", "Valor")))
        assertNotNull(MapeamentoColunas.deCabecalho(cab("Data", "Conta", "Entrada")))
        assertNull(MapeamentoColunas.deCabecalho(emptyList()))
        // Aba de resumo: o cabeçalho real está em outra linha.
        assertNull(MapeamentoColunas.deCabecalho(cab("Resumo de março", "")))
    }

    @Test
    fun `numeros no cabecalho nao quebram o mapeamento`() {
        assertNotNull(MapeamentoColunas.deCabecalho(listOf(Celula.Numero(2026.0), Celula.Texto("Data"), Celula.Texto("Descrição"))))
    }
}
