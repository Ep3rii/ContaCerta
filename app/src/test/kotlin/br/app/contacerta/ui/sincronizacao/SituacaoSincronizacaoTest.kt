package br.app.contacerta.ui.sincronizacao

import br.app.contacerta.data.arquivonuvem.ErroVinculo
import br.app.contacerta.data.arquivonuvem.VinculoNuvem
import org.junit.Test
import kotlin.test.assertEquals

/** Spec 002, US1-3 e US3-1: a situação mostrada na tela. */
class SituacaoSincronizacaoTest {
    private val vinculo = VinculoNuvem("content://x", "a", "", "", "", 1, 1)

    private fun situacao(
        erro: ErroVinculo? = null,
        estado: SincronizacaoUiState = SincronizacaoUiState(),
    ): SituacaoSincronizacao = estado.copy(vinculo = vinculo.copy(erro = erro)).situacao

    @Test
    fun `falha passageira e alteracao nova ficam pendentes, e so o que exige acao vira erro`() {
        assertEquals(SituacaoSincronizacao.SINCRONIZADO, situacao())
        assertEquals(SituacaoSincronizacao.PENDENTE, situacao(ErroVinculo.FALHA))
        assertEquals(SituacaoSincronizacao.PENDENTE, situacao(estado = SincronizacaoUiState(temAlteracoes = true)))
        assertEquals(SituacaoSincronizacao.ERRO, situacao(ErroVinculo.SENHA))
        assertEquals(SituacaoSincronizacao.SINCRONIZANDO, situacao(ErroVinculo.SENHA, SincronizacaoUiState(emAndamento = true)))
    }
}
