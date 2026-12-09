package br.app.contacerta.domain.regra

import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.TipoCategoria
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CategoriasDeTransferenciaTest {
    private var idGrupo = 0
    private val grupos = GrupoInterno.faltantes(emptyList()) { "g${++idGrupo}" }
    private var seq = 0

    @Test
    fun `app vazio ganha as duas categorias, ligadas ao grupo de transferencia`() {
        val novas = CategoriasDeTransferencia.faltantes(emptyList(), grupos) { "c${++seq}" }
        assertEquals(listOf("TRANSF SAIDA", "TRANSF ENTRADA"), novas.map { it.nome })
        assertTrue(novas.all { it.tipo == TipoCategoria.TRANSFERENCIA && it.grupoPadraoId == GrupoInterno.TRANSFERENCIA.em(grupos)?.id })
    }

    @Test
    fun `existentes ficam como estao e arquivadas voltam`() {
        val saida = Categoria("s", "Transf Saida", TipoCategoria.TRANSFERENCIA, arquivada = true)
        val entrada = Categoria("e", "TRANSF ENTRADA", TipoCategoria.TRANSFERENCIA)
        assertEquals(listOf(saida.copy(arquivada = false)), CategoriasDeTransferencia.faltantes(listOf(saida, entrada), grupos) { "x" })
    }
}
