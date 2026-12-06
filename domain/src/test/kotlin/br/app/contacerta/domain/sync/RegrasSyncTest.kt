package br.app.contacerta.domain.sync

import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Subcategoria
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.model.TipoLancamento
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** T132 — LWW (updated_at, desempate por device_id), tombstone definitivo e mescla por nome (U1). */
class RegrasSyncTest {
    private fun v(
        t: Long,
        d: String = "a",
        x: Boolean = false,
    ) = Versao(t, d, x)

    @Test
    fun `vence a alteracao mais nova e no empate o maior device_id`() {
        assertTrue(RegrasSync.remotoVence(v(100), v(101)))
        assertFalse(RegrasSync.remotoVence(v(101), v(100)))
        assertTrue(RegrasSync.remotoVence(v(100, "a"), v(100, "b")))
        assertFalse(RegrasSync.remotoVence(v(100, "b"), v(100, "a")))
        assertFalse(RegrasSync.remotoVence(v(100, "a"), v(100, "a")), "empate total: o local fica (o servidor também descarta)")
    }

    @Test
    fun `decisao do pull`() {
        assertEquals(DecisaoPull.INSERIR, RegrasSync.decidir(null, false, v(1)))
        assertEquals(DecisaoPull.SUBSTITUIR, RegrasSync.decidir(v(999), false, v(1)), "sem alteração pendente, o servidor manda")
        assertEquals(DecisaoPull.SUBSTITUIR, RegrasSync.decidir(v(1), true, v(2)))
        assertEquals(DecisaoPull.MANTER_LOCAL, RegrasSync.decidir(v(3), true, v(2)))
    }

    @Test
    fun `tombstone nunca reativa`() {
        assertTrue(RegrasSync.excluidoApos(v(1, x = true), v(5)), "remoto ativo mais novo não reativa o excluído local")
        assertTrue(RegrasSync.excluidoApos(v(5), v(1, x = true)))
        assertTrue(RegrasSync.excluidoApos(null, v(1, x = true)))
        assertFalse(RegrasSync.excluidoApos(v(1), v(2)))
    }

    @Test
    fun `mescla reaponta todas as referencias`() {
        val mapa = mapOf("contaL" to "contaR", "catL" to "catR", "subL" to "subR", "grpL" to "grpR")
        val l =
            Lancamento(
                "l",
                LocalDate(2026, 3, 1),
                TipoLancamento.TRANSFERENCIA,
                "contaL",
                "contaL",
                "x",
                "catL",
                "subL",
                "grpL",
            )
        val r = RegrasSync.reapontar(l, mapa)
        assertEquals(
            listOf("contaR", "contaR", "catR", "subR", "grpR"),
            listOf(r.contaId, r.contaVinculadaId, r.categoriaId, r.subcategoriaId, r.grupoId),
        )
        assertTrue(RegrasSync.afetado(l, mapa))
        val outro = l.copy(contaId = "x", contaVinculadaId = null, categoriaId = "y", subcategoriaId = null, grupoId = "z")
        assertFalse(RegrasSync.afetado(outro, mapa))
        assertEquals("grpR", RegrasSync.reapontar(Categoria("c", "C", TipoCategoria.DESPESA, grupoPadraoId = "grpL"), mapa).grupoPadraoId)
        assertEquals(null, RegrasSync.reapontar(Categoria("c", "C", TipoCategoria.DESPESA), mapa).grupoPadraoId)
        assertEquals("catR", RegrasSync.reapontar(Subcategoria("s", "catL", "S"), mapa).categoriaId)
    }
}
