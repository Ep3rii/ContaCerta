package br.app.contacerta.data.sync

import br.app.contacerta.data.db.entity.SyncLogEntity
import org.junit.Test
import kotlin.test.assertEquals

/** Regra do indicador de sincronização (FR-031). */
class StatusSyncTest {
    private fun log(vararg itens: Pair<String, String?>) =
        itens.mapIndexed { i, (resultado, codigo) -> SyncLogEntity(10L - i, 1_000L - i, resultado, codigo) }

    @Test
    fun `em andamento vence tudo`() = assertEquals(IndicadorSync.Sincronizando, StatusSync(true, 5, log("ERRO" to "HTTP_500")).indicador)

    @Test
    fun `sem log e sem pendencias esta sincronizado sem data`() =
        assertEquals(IndicadorSync.Sincronizado(null), StatusSync(false, 0, emptyList()).indicador)

    @Test
    fun `pendencias ou falta de rede ficam pendentes com o ultimo sucesso`() {
        assertEquals(IndicadorSync.Pendente(2, 1_000L), StatusSync(false, 2, log("SUCESSO" to null)).indicador)
        assertEquals(
            IndicadorSync.Pendente(0, 999L),
            StatusSync(false, 0, log("ERRO" to SyncEngine.CODIGO_SEM_REDE, "SUCESSO" to null)).indicador,
        )
    }

    @Test
    fun `erro do ultimo ciclo aparece e sessao expirada pede login`() {
        val status = StatusSync(false, 1, log("ERRO" to SyncEngine.CODIGO_SESSAO, "ERRO" to "HTTP_500", "SUCESSO" to null))
        assertEquals(IndicadorSync.Erro(SyncEngine.CODIGO_SESSAO, true, 998L), status.indicador)
        assertEquals(2, status.erros.size)
        assertEquals(IndicadorSync.Erro("HTTP_500", false, null), StatusSync(false, 0, log("ERRO" to "HTTP_500")).indicador)
    }

    @Test
    fun `sucesso depois de erro volta a sincronizado`() =
        assertEquals(IndicadorSync.Sincronizado(1_000L), StatusSync(false, 0, log("SUCESSO" to null, "ERRO" to "HTTP_500")).indicador)
}
