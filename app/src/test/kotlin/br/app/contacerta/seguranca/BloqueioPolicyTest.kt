package br.app.contacerta.seguranca

import br.app.contacerta.domain.model.Preferencias
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** T150 — quando exigir desbloqueio (FR-033, US8-1). */
class BloqueioPolicyTest {
    private val agora = 1_000_000L

    @Test
    fun `padrao e 1 minuto e as opcoes sao as da spec`() {
        assertEquals(60, Preferencias().tempoBloqueioS)
        assertEquals(listOf(0, 30, 60, 300, 900), Preferencias.TEMPOS_BLOQUEIO_S)
    }

    @Test
    fun `desativado nunca bloqueia`() = assertFalse(BloqueioPolicy.exigeDesbloqueio(false, 0, null, agora))

    @Test
    fun `processo recriado sempre exige desbloqueio`() {
        Preferencias.TEMPOS_BLOQUEIO_S.forEach { assertTrue(BloqueioPolicy.exigeDesbloqueio(true, it, null, agora)) }
    }

    @Test
    fun `volta do segundo plano respeita o tempo configurado`() {
        Preferencias.TEMPOS_BLOQUEIO_S.forEach { t ->
            val limite = t * 1_000L
            if (t > 0) assertFalse(BloqueioPolicy.exigeDesbloqueio(true, t, agora - limite + 1, agora), "antes de $t s")
            assertTrue(BloqueioPolicy.exigeDesbloqueio(true, t, agora - limite, agora), "com $t s")
        }
    }

    @Test
    fun `imediatamente bloqueia em qualquer volta`() = assertTrue(BloqueioPolicy.exigeDesbloqueio(true, 0, agora, agora))
}
