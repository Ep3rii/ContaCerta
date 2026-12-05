package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.testutil.Fabrica
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SugestaoCategoriaTest {
    private val lazer = Categoria("c-laz", "Lazer", TipoCategoria.DESPESA)

    @Test
    fun `descricao igual, ignorando acentos e maiusculas, sugere a classificacao mais recente`() {
        val historico =
            listOf(
                Fabrica.lancamento(
                    id = "a",
                    data = LocalDate(2026, 1, 5),
                    descricao = "Padaria São João",
                    categoria = lazer,
                    grupoId = "g1",
                ),
                Fabrica.lancamento(
                    id = "b",
                    data = LocalDate(2026, 2, 5),
                    descricao = "padaria sao joao",
                    grupoId = "g2",
                ),
            )
        val s = SugestaoCategoria.sugerir("PADARIA SÃO JOÃO", historico)!!
        assertEquals(Fabrica.alimentacao.id, s.categoriaId)
        assertEquals("g2", s.grupoId)
    }

    @Test
    fun `sem igual, usa as 3 primeiras palavras`() {
        val historico = listOf(Fabrica.lancamento(descricao = "Pix para Maria aluguel março", categoria = lazer))
        assertEquals(lazer.id, SugestaoCategoria.sugerir("pix para maria", historico)?.categoriaId)
        assertEquals(lazer.id, SugestaoCategoria.sugerir("Pix para Maria abril", historico)?.categoriaId)
    }

    @Test
    fun `menos de 3 palavras sem igual nao sugere`() {
        val historico = listOf(Fabrica.lancamento(descricao = "Uber casa trabalho"))
        assertNull(SugestaoCategoria.sugerir("uber", historico))
        assertNull(SugestaoCategoria.sugerir("Outra coisa qualquer", historico))
        assertNull(SugestaoCategoria.sugerir("", historico))
    }

    @Test
    fun `transferencias nao entram nas sugestoes`() {
        val historico = listOf(Fabrica.lancamento(descricao = "Supermercado").copy(ehTransferencia = true))
        assertNull(SugestaoCategoria.sugerir("Supermercado", historico))
    }

    @Test
    fun `grupo padrao da categoria (US5-4)`() {
        assertEquals(Fabrica.necessidades.id, SugestaoCategoria.grupoPadrao(Fabrica.alimentacao))
        assertNull(SugestaoCategoria.grupoPadrao(Fabrica.naoClassificado))
    }
}
